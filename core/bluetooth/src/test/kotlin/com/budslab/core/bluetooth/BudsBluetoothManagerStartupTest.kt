package com.budslab.core.bluetooth

import android.content.BroadcastReceiver
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudsBluetoothManagerStartupTest {

    @Test
    fun `BudsBluetoothManager constructs initial disconnected state without NullPointerException`() {
        val stubContext = object : ContextWrapper(null) {
            override fun getSystemService(name: String): Any? = null

            override fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?): Intent? = null

            override fun registerReceiver(
                receiver: BroadcastReceiver?,
                filter: IntentFilter?,
                flags: Int
            ): Intent? = null
        }

        val manager = BudsBluetoothManager(stubContext)
        val initialState = manager.deviceState.value

        assertFalse(initialState.isConnected)
        assertTrue(
            "Expected startup log message in initial diagnosticLog, got: ${initialState.diagnosticLog}",
            initialState.diagnosticLog.contains("Initialising Bluetooth monitor")
        )
    }
}
