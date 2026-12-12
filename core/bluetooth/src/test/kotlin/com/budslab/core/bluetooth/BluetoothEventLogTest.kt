package com.budslab.core.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class BluetoothEventLogTest {

    @Test
    fun `logger can be created and used without Android initialization`() {
        val log = BluetoothEventLog()
        log.add("Initialising Bluetooth monitor")
        log.add("A2DP proxy connected")

        val snapshot = log.snapshot()
        assertEquals(2, snapshot.size)
        assertEquals("A2DP proxy connected", snapshot[0])
        assertEquals("Initialising Bluetooth monitor", snapshot[1])
    }

    @Test
    fun `enforces maximum 40 entries and discards oldest entries`() {
        val log = BluetoothEventLog(maxEntries = 40)
        for (i in 1..55) {
            log.add("event-$i")
        }

        val snapshot = log.snapshot()
        assertEquals(40, snapshot.size)
        assertEquals("event-55", snapshot.first())
        assertEquals("event-16", snapshot.last())
    }

    @Test
    fun `handles concurrent add and snapshot operations safely`() {
        val log = BluetoothEventLog(maxEntries = 40)
        val threads = 6
        val perThreadAdds = 100
        val executor = Executors.newFixedThreadPool(threads)
        val latch = CountDownLatch(threads)

        for (t in 0 until threads) {
            executor.submit {
                try {
                    for (i in 0 until perThreadAdds) {
                        log.add("t$t-$i")
                        val snap = log.snapshot()
                        assertTrue(snap.size <= 40)
                    }
                } finally {
                    latch.countDown()
                }
            }
        }

        assertTrue("Concurrent tasks timed out", latch.await(10, TimeUnit.SECONDS))
        executor.shutdown()
        assertEquals(40, log.snapshot().size)
    }
}
