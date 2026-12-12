package com.budslab.domain.model

/**
 * Capability status for Bluetooth and Android system audio features.
 * Never fake or claim unsupported capabilities.
 */
enum class CapabilitySupport {
    SUPPORTED,
    PARTIAL,
    UNAVAILABLE,
    REQUIRES_HARDWARE_VERIFICATION
}

data class BudsCapability(
    val name: String,
    val support: CapabilitySupport,
    val detail: String
)

enum class AncMode {
    OFF,
    ANC,
    AMBIENT,
    UNAVAILABLE
}

data class BudsDeviceState(
    val isConnected: Boolean = false,
    val isGalaxyBudsCore: Boolean = false,
    val deviceName: String = "Not Connected",
    val macAddress: String = "",
    val modelCode: String = "SM-R410",
    val a2dpConnected: Boolean = false,
    val sppChannelConnected: Boolean = false,
    val codecName: String = "Unknown",
    val sampleRateHz: Int = 0,
    val bitsPerSample: Int = 0,
    val overallBatteryPercent: Int? = null,
    val leftBatteryPercent: Int? = null,
    val rightBatteryPercent: Int? = null,
    val caseBatteryPercent: Int? = null,
    val ancMode: AncMode = AncMode.UNAVAILABLE,
    val firmwareVersion: String? = null,
    val discoveredUuids: List<String> = emptyList(),
    val capabilities: List<BudsCapability> = emptyList(),
    val diagnosticLog: List<String> = emptyList()
)

data class SystemAudioCapabilities(
    val androidApiLevel: Int,
    val deviceModel: String,
    val globalMixProcessingAvailable: Boolean,
    val dynamicsProcessingSupported: Boolean,
    val equalizerEffectSupported: Boolean,
    val sessionEffectActive: Boolean,
    val activeSessionId: Int,
    val availableEffectDescriptors: List<String>,
    val limitationSummary: String
)
