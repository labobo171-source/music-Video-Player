package com.labobo.djmixer

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Decodes up to 75 seconds of a selected audio document and estimates tempo
 * from the PCM energy-onset envelope. This is signal analysis, not metadata lookup.
 */
object BpmAnalyzer {
    suspend fun analyze(context: Context, uri: Uri): Int? = withContext(Dispatchers.IO) {
        runCatching { decodeAndEstimate(context, uri) }.getOrNull()
    }

    private fun decodeAndEstimate(context: Context, uri: Uri): Int? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                extractor.setDataSource(pfd.fileDescriptor)
                var audioTrack = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val candidate = extractor.getTrackFormat(i)
                    val mime = candidate.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("audio/")) {
                        audioTrack = i
                        format = candidate
                        break
                    }
                }
                if (audioTrack < 0 || format == null) return null
                extractor.selectTrack(audioTrack)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
                decoder = MediaCodec.createDecoderByType(mime)
                decoder!!.configure(format, null, null, 0)
                decoder!!.start()

                val samples = ArrayList<Float>(11025 * 60)
                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                var pcmEncoding = 2
                val maxUs = 75_000_000L
                var lastProgressUs = 0L

                while (!outputDone && samples.size < 11025 * 75) {
                    if (!inputDone) {
                        val inputIndex = decoder!!.dequeueInputBuffer(10_000)
                        if (inputIndex >= 0) {
                            val input = decoder!!.getInputBuffer(inputIndex)!!
                            input.clear()
                            val time = extractor.sampleTime
                            if (time < 0 || time > maxUs) {
                                decoder!!.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val size = extractor.readSampleData(input, 0)
                                if (size < 0) {
                                    decoder!!.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    decoder!!.queueInputBuffer(inputIndex, 0, size, time, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    when (val outputIndex = decoder!!.dequeueOutputBuffer(info, 10_000)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val out = decoder!!.outputFormat
                            sampleRate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            channels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                            pcmEncoding = if (out.containsKey(MediaFormat.KEY_PCM_ENCODING)) out.getInteger(MediaFormat.KEY_PCM_ENCODING) else 2
                        }
                        MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        else -> if (outputIndex >= 0) {
                            val output = decoder!!.getOutputBuffer(outputIndex)
                            if (output != null && info.size > 0) {
                                output.position(info.offset)
                                output.limit(info.offset + info.size)
                                val buffer = output.slice().order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                val bytesPerSample = if (pcmEncoding == 4) 4 else 2
                                val frameBytes = channels * bytesPerSample
                                val frames = buffer.remaining() / frameBytes
                                val stride = (sampleRate / 11025.0).coerceAtLeast(1.0)
                                var sourceFrame = 0
                                while (sourceFrame < frames && samples.size < 11025 * 75) {
                                    var mono = 0f
                                    for (channel in 0 until channels) {
                                        val offset = sourceFrame * frameBytes + channel * bytesPerSample
                                        val value = if (pcmEncoding == 4) buffer.getFloat(offset) else buffer.getShort(offset).toFloat() / 32768f
                                        mono += value
                                    }
                                    if (sourceFrame % stride.toInt().coerceAtLeast(1) == 0) {
                                        samples.add((mono / channels).coerceIn(-1f, 1f))
                                    }
                                    sourceFrame++
                                }
                            }
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                            decoder!!.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                    if (samples.size > 11025 * 12) {
                        val approximateUs = samples.size.toLong() * 1_000_000L / 11025L
                        if (approximateUs - lastProgressUs > 20_000_000L) lastProgressUs = approximateUs
                    }
                }
                decoder!!.stop()
                decoder!!.release()
                decoder = null
                return estimateFromPcm(samples)
            }
            return null
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            extractor.release()
        }
    }

    private fun estimateFromPcm(samples: List<Float>): Int? {
        if (samples.size < 11025 * 8) return null
        val window = 110 // about 10 ms at 11.025 kHz
        val rms = ArrayList<Double>(samples.size / window)
        var i = 0
        while (i + window <= samples.size) {
            var energy = 0.0
            for (j in i until i + window) {
                val value = samples[j].toDouble()
                energy += value * value
            }
            rms.add(sqrt(energy / window))
            i += window
        }
        if (rms.size < 400) return null
        val onset = DoubleArray(rms.size)
        for (n in 1 until rms.size) onset[n] = (rms[n] - rms[n - 1]).coerceAtLeast(0.0)
        val mean = onset.average()
        for (n in onset.indices) onset[n] -= mean

        var bestLag = 0
        var bestScore = Double.NEGATIVE_INFINITY
        // 70–180 BPM, envelope resolution approximately 100 frames/second.
        for (lag in 33..86) {
            var score = 0.0
            var normA = 0.0
            var normB = 0.0
            for (n in lag until onset.size) {
                val a = onset[n]
                val b = onset[n - lag]
                score += a * b
                normA += a * a
                normB += b * b
            }
            val normalized = score / sqrt((normA * normB).coerceAtLeast(1e-12))
            if (normalized > bestScore) {
                bestScore = normalized
                bestLag = lag
            }
        }
        if (bestLag == 0 || bestScore < 0.04) return null
        var bpm = (6000.0 / bestLag).toInt()
        while (bpm < 80) bpm *= 2
        while (bpm > 170) bpm /= 2
        return bpm.takeIf { it in 70..180 && bestScore >= 0.04 }
    }
}
