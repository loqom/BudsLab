package com.budslab.core.bluetooth

/**
 * Thread-safe bounded event log for Bluetooth diagnostics.
 * Independent of Android Context so it is safe during early construction and unit testing.
 */
internal class BluetoothEventLog(
    private val maxEntries: Int = 40
) {
    private val lock = Any()
    private val entries = mutableListOf<String>()

    fun add(message: String) {
        synchronized(lock) {
            entries.add(0, message)
            while (entries.size > maxEntries) {
                entries.removeAt(entries.lastIndex)
            }
        }
    }

    fun snapshot(): List<String> = synchronized(lock) {
        entries.toList()
    }
}
