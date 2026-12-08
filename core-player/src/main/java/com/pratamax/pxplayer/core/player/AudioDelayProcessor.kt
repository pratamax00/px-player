package com.pratamax.pxplayer.core.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Real-time PCM audio delay/advance processor for Bluetooth/TWS lip-sync adjustment.
 * Positive delayMs delays audio (inserts silence into ring buffer).
 * Negative delayMs advances audio (drops initial PCM frames).
 */
@OptIn(UnstableApi::class)
class AudioDelayProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetDelayMs: Int = 0

    private var ringBuffer: ByteArray = ByteArray(0)
    private var writePos: Int = 0
    private var readPos: Int = 0
    private var bufferedBytes: Int = 0
    private var bytesToDrop: Int = 0
    private var lastAppliedDelayMs: Int = 0

    fun setDelayMs(delayMs: Int) {
        targetDelayMs = delayMs.coerceIn(-1000, 1000)
    }

    fun getDelayMs(): Int = targetDelayMs

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun isActive(): Boolean {
        return super.isActive()
    }

    private fun bytesPerMs(): Int {
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(2)
        return ((sr.toLong() * bpf.toLong()) / 1000L).toInt().coerceAtLeast(bpf)
    }

    private fun alignFrame(bytes: Int): Int {
        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(2)
        return (bytes / bpf) * bpf
    }

    private fun reconfigureDelayIfNeeded() {
        val desired = targetDelayMs
        if (desired == lastAppliedDelayMs) return
        lastAppliedDelayMs = desired
        val bms = bytesPerMs()
        if (desired > 0) {
            val needed = alignFrame(desired * bms)
            ringBuffer = ByteArray(needed.coerceAtLeast(inputAudioFormat.bytesPerFrame.coerceAtLeast(2)))
            writePos = 0
            readPos = 0
            bufferedBytes = 0
            bytesToDrop = 0
        } else if (desired < 0) {
            ringBuffer = ByteArray(0)
            writePos = 0
            readPos = 0
            bufferedBytes = 0
            bytesToDrop = alignFrame(abs(desired) * bms)
        } else {
            ringBuffer = ByteArray(0)
            writePos = 0
            readPos = 0
            bufferedBytes = 0
            bytesToDrop = 0
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        reconfigureDelayIfNeeded()
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val delay = lastAppliedDelayMs
        if (delay == 0) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        if (delay < 0) {
            if (bytesToDrop > 0) {
                val dropNow = minOf(remaining, bytesToDrop)
                inputBuffer.position(inputBuffer.position() + dropNow)
                bytesToDrop -= dropNow
            }
            val left = inputBuffer.remaining()
            if (left > 0) {
                val out = replaceOutputBuffer(left)
                out.put(inputBuffer)
                out.flip()
            }
            return
        }

        // Positive delay: circular ring buffer
        val cap = ringBuffer.size
        if (cap <= 0) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val out = replaceOutputBuffer(remaining)
        var toProcess = remaining
        while (toProcess > 0) {
            val b = inputBuffer.get()
            if (bufferedBytes < cap) {
                // Still filling delay buffer: emit silence
                ringBuffer[writePos] = b
                writePos = (writePos + 1) % cap
                bufferedBytes++
                out.put(0.toByte())
            } else {
                // Buffer full: emit oldest byte, push newest byte
                out.put(ringBuffer[readPos])
                ringBuffer[writePos] = b
                readPos = (readPos + 1) % cap
                writePos = (writePos + 1) % cap
            }
            toProcess--
        }
        out.flip()
    }

    override fun onFlush() {
        writePos = 0
        readPos = 0
        bufferedBytes = 0
        lastAppliedDelayMs = Int.MIN_VALUE
    }

    override fun onReset() {
        ringBuffer = ByteArray(0)
        writePos = 0
        readPos = 0
        bufferedBytes = 0
        bytesToDrop = 0
        lastAppliedDelayMs = 0
    }
}
