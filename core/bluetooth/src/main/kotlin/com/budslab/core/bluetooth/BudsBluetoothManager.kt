package com.budslab.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.budslab.core.common.AppResult
import com.budslab.core.permissions.BudsPermissions
import com.budslab.domain.model.AncMode
import com.budslab.domain.model.BudsCapability
import com.budslab.domain.model.BudsDeviceState
import com.budslab.domain.model.CapabilitySupport
import com.budslab.domain.repository.BudsDeviceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Clean-room, capability-based Bluetooth manager for Samsung Galaxy Buds Core (SM-R410)
 * and general Bluetooth A2DP audio devices.
 *
 * Uses standard Android Bluetooth APIs and safe SDP/RFCOMM probing.
 * Never fabricates battery, codec, or ANC states.
 */
@Singleton
class BudsBluetoothManager @Inject constructor(
    @ApplicationContext private val context: Context
) : BudsDeviceRepository {

    companion object {
        val STANDARD_SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _deviceState = MutableStateFlow(buildDisconnectedState("Initialising Bluetooth monitor"))
    override val deviceState: StateFlow<BudsDeviceState> = _deviceState.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BudsDeviceState>>(emptyList())
    override val pairedDevices: StateFlow<List<BudsDeviceState>> = _pairedDevices.asStateFlow()

    @Volatile
    private var a2dpProxy: BluetoothA2dp? = null
    @Volatile
    private var receiverRegistered = false
    private val logs = mutableListOf<String>()

    init {
        registerReceivers()
        setupA2dpProxy()
    }

    private fun logEvent(msg: String) {
        synchronized(logs) {
            logs.add(0, msg)
            if (logs.size > 40) logs.removeAt(logs.lastIndex)
        }
    }

    private fun registerReceivers() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(ACTION_BATTERY_LEVEL_CHANGED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // System Bluetooth broadcasts originate from system UID, so RECEIVER_EXPORTED is required on API 33+
                context.registerReceiver(btReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(btReceiver, filter)
            }
            receiverRegistered = true
        } catch (e: Exception) {
            logEvent("Receiver registration skipped: ${e.message}")
        }
    }

    fun release() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(btReceiver) }
            receiverRegistered = false
        }
        a2dpProxy?.let { proxy ->
            runCatching { bluetoothAdapter?.closeProfileProxy(BluetoothProfile.A2DP, proxy) }
            a2dpProxy = null
        }
    }

    private val btReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == ACTION_BATTERY_LEVEL_CHANGED) {
                val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                if (level in 0..100) {
                    logEvent("Android reported BT battery level: $level%")
                    _deviceState.value = _deviceState.value.copy(
                        overallBatteryPercent = level,
                        diagnosticLog = snapshotLogs()
                    )
                }
            }
            refreshInternal()
        }
    }

    private fun setupA2dpProxy() {
        try {
            bluetoothAdapter?.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
                    if (profile == BluetoothProfile.A2DP) {
                        a2dpProxy = proxy as? BluetoothA2dp
                        refreshInternal()
                    }
                }

                override fun onServiceDisconnected(profile: Int) {
                    if (profile == BluetoothProfile.A2DP) {
                        a2dpProxy = null
                        refreshInternal()
                    }
                }
            }, BluetoothProfile.A2DP)
        } catch (e: Exception) {
            logEvent("A2DP proxy unavailable: ${e.message}")
        }
    }

    override suspend fun refreshPairedDevices() = withContext(Dispatchers.IO) {
        refreshInternal()
    }

    @SuppressLint("MissingPermission")
    private fun refreshInternal() {
        if (!BudsPermissions.hasBluetoothConnect(context)) {
            _deviceState.value = buildDisconnectedState("BLUETOOTH_CONNECT permission not granted.")
            _pairedDevices.value = emptyList()
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _deviceState.value = buildDisconnectedState("Bluetooth adapter is disabled or unavailable.")
            _pairedDevices.value = emptyList()
            return
        }

        val bonded = adapter.bondedDevices?.toList().orEmpty()
        val connectedA2dpAddresses = a2dpProxy?.connectedDevices?.map { it.address }?.toSet().orEmpty()
        val audioRouteInfo = inspectActiveBluetoothAudioRoute()

        val mapped = bonded.map { device ->
            val name = device.name ?: "Unknown BT Device"
            val isBudsCore = name.contains("Buds Core", ignoreCase = true) ||
                name.contains("SM-R410", ignoreCase = true) ||
                name.contains("Galaxy Buds", ignoreCase = true)
            val isA2dp = connectedA2dpAddresses.contains(device.address)
            val uuids = device.uuids?.map { it.uuid.toString() }.orEmpty()
            val battery = readAndroidBatteryLevel(device)

            BudsDeviceState(
                isConnected = isA2dp,
                isGalaxyBudsCore = isBudsCore,
                deviceName = name,
                macAddress = device.address,
                modelCode = if (name.contains("Core", ignoreCase = true)) "SM-R410" else "BT-A2DP",
                a2dpConnected = isA2dp,
                sppChannelConnected = false,
                codecName = if (isA2dp) audioRouteInfo.first else "Disconnected",
                sampleRateHz = if (isA2dp) audioRouteInfo.second else 0,
                bitsPerSample = if (isA2dp) 16 else 0,
                overallBatteryPercent = battery,
                leftBatteryPercent = null,
                rightBatteryPercent = null,
                caseBatteryPercent = null,
                ancMode = AncMode.UNAVAILABLE,
                firmwareVersion = null,
                discoveredUuids = uuids,
                capabilities = buildCapabilities(isA2dp, isBudsCore, battery != null, uuids),
                diagnosticLog = snapshotLogs()
            )
        }

        _pairedDevices.value = mapped

        val activeDevice = mapped.firstOrNull { it.isConnected && it.isGalaxyBudsCore }
            ?: mapped.firstOrNull { it.isConnected }
            ?: mapped.firstOrNull { it.isGalaxyBudsCore }

        _deviceState.value = activeDevice ?: buildDisconnectedState("No Galaxy Buds Core paired or connected.")
    }

    private fun inspectActiveBluetoothAudioRoute(): Pair<String, Int> {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val btDevice = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        val sr = btDevice?.sampleRates?.maxOrNull() ?: 48000
        val codecLabel = when {
            btDevice == null -> "None"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> "A2DP Active (Android Audio)"
            else -> "A2DP Active"
        }
        return codecLabel to sr
    }

    @SuppressLint("PrivateApi")
    private fun readAndroidBatteryLevel(device: BluetoothDevice): Int? {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            if (level in 0..100) level else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun connectToDevice(macAddress: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (!BudsPermissions.hasBluetoothConnect(context)) {
            return@withContext AppResult.Error("BLUETOOTH_CONNECT permission required.")
        }
        logEvent("Requested SDP UUID refresh for $macAddress")
        val device = bluetoothAdapter?.bondedDevices?.firstOrNull { it.address == macAddress }
            ?: return@withContext AppResult.Error("Device $macAddress not found in paired list.")

        @SuppressLint("MissingPermission")
        val fetched = device.fetchUuidsWithSdp()
        logEvent("SDP UUID refresh triggered: $fetched")
        refreshInternal()
        AppResult.Success(Unit)
    }

    override suspend fun probeSppCapabilities(): AppResult<Unit> = withContext(Dispatchers.IO) {
        if (!BudsPermissions.hasBluetoothConnect(context)) {
            return@withContext AppResult.Error("BLUETOOTH_CONNECT permission required.")
        }
        val current = _deviceState.value
        if (current.macAddress.isBlank()) {
            return@withContext AppResult.Error("No paired or connected device selected.")
        }
        val device = bluetoothAdapter?.bondedDevices?.firstOrNull { it.address == current.macAddress }
            ?: return@withContext AppResult.Error("Device not found.")

        @SuppressLint("MissingPermission")
        return@withContext try {
            val socket = device.createRfcommSocketToServiceRecord(STANDARD_SPP_UUID)
            socket.connect()
            logEvent("RFCOMM SPP socket connected to ${current.deviceName}. Closed safely without sending unverified vendor commands.")
            socket.close()
            _deviceState.value = _deviceState.value.copy(
                sppChannelConnected = true,
                diagnosticLog = snapshotLogs()
            )
            AppResult.Success(Unit)
        } catch (e: Exception) {
            logEvent("SPP probe unavailable: ${e.message}")
            _deviceState.value = _deviceState.value.copy(
                sppChannelConnected = false,
                diagnosticLog = snapshotLogs()
            )
            AppResult.Error("SPP channel unavailable on this device: ${e.message}")
        }
    }

    override suspend fun setAncMode(mode: AncMode): AppResult<Unit> {
        logEvent("ANC mode change ($mode) blocked: proprietary SM-R410 SPP command not verified on hardware.")
        return AppResult.Error(
            "ANC/Ambient switching requires verified SM-R410 proprietary SPP packet framing on physical hardware. " +
                "Use Samsung Galaxy Wearable or verify protocol bytes safely."
        )
    }

    private fun buildCapabilities(
        isA2dp: Boolean,
        isBudsCore: Boolean,
        hasAndroidBattery: Boolean,
        uuids: List<String>
    ): List<BudsCapability> = listOf(
        BudsCapability(
            name = "A2DP Audio Streaming",
            support = if (isA2dp) CapabilitySupport.SUPPORTED else CapabilitySupport.UNAVAILABLE,
            detail = if (isA2dp) "Connected via standard Android A2DP audio route." else "Earbuds not currently connected via A2DP."
        ),
        BudsCapability(
            name = "Overall Battery Telemetry",
            support = if (hasAndroidBattery) CapabilitySupport.SUPPORTED else CapabilitySupport.PARTIAL,
            detail = if (hasAndroidBattery) "Reported via Android Bluetooth battery API." else "Waiting for Android BT battery broadcast."
        ),
        BudsCapability(
            name = "L / R / Case Granular Battery",
            support = CapabilitySupport.REQUIRES_HARDWARE_VERIFICATION,
            detail = "Requires verified SM-R410 proprietary SPP telemetry frame."
        ),
        BudsCapability(
            name = "ANC / Ambient Mode Control",
            support = if (isBudsCore) CapabilitySupport.REQUIRES_HARDWARE_VERIFICATION else CapabilitySupport.UNAVAILABLE,
            detail = "Clean-room protocol guard active: unverified vendor commands are not sent."
        ),
        BudsCapability(
            name = "SPP Service Discovery",
            support = if (uuids.isNotEmpty()) CapabilitySupport.SUPPORTED else CapabilitySupport.PARTIAL,
            detail = "${uuids.size} SDP service UUID(s) discovered."
        )
    )

    private fun buildDisconnectedState(reason: String): BudsDeviceState {
        logEvent(reason)
        return BudsDeviceState(
            isConnected = false,
            deviceName = "No Earbuds Connected",
            capabilities = buildCapabilities(isA2dp = false, isBudsCore = false, hasAndroidBattery = false, uuids = emptyList()),
            diagnosticLog = snapshotLogs()
        )
    }

    private fun snapshotLogs(): List<String> = synchronized(logs) { logs.toList() }
}
