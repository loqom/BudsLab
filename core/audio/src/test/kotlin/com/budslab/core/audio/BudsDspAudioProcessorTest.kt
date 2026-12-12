package com.budslab.core.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class BudsDspAudioProcessorTest {

    @Test
    fun `preserves PCM_FLOAT encoding when input is PCM_FLOAT`() {
        val processor = BudsDspAudioProcessor()
        val inputFormat = AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT)
        val outputFormat = processor.configure(inputFormat)
        processor.flush()

        assertEquals(C.ENCODING_PCM_FLOAT, outputFormat.encoding)
        assertEquals(48000, outputFormat.sampleRate)
        assertEquals(2, outputFormat.channelCount)

        val frames = 256
        val inputBuf = ByteBuffer.allocateDirect(frames * 2 * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val s = sin(2.0 * PI * 440.0 * i / 48000.0).toFloat() * 0.4f
            inputBuf.putFloat(s)
            inputBuf.putFloat(s)
        }
        inputBuf.flip()

        processor.queueInput(inputBuf)
        val outBuf = processor.output
        assertEquals(frames * 2 * 4, outBuf.remaining())
        while (outBuf.hasRemaining()) {
            val v = outBuf.float
            assertTrue("Output float sample not finite", v.isFinite())
            assertTrue("Output float exceeded +/-1.0", abs(v) <= 1.0f)
        }
    }

    @Test
    fun `falls back to PCM_16BIT when input is PCM_16BIT and updates metrics on bypass`() {
        val processor = BudsDspAudioProcessor()
        processor.playerBypass = true
        val inputFormat = AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        val outputFormat = processor.configure(inputFormat)
        processor.flush()

        assertEquals(C.ENCODING_PCM_16BIT, outputFormat.encoding)

        val frames = 256
        val inputBuf = ByteBuffer.allocateDirect(frames * 2 * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * 1000.0 * i / 44100.0) * 16000.0).toInt().toShort()
            inputBuf.putShort(s)
            inputBuf.putShort(s)
        }
        inputBuf.flip()

        processor.queueInput(inputBuf)
        val outBuf = processor.output
        assertEquals(frames * 2 * 2, outBuf.remaining())
        assertTrue("Metrics should still update during bypass", processor.metrics.value.peakLeftDb > -12f)
    }
}
