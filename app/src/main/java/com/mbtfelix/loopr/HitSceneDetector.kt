package com.mbtfelix.loopr

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sqrt

private const val SKIP_FIRST_SECONDS = 15L
private const val SAMPLE_BUFFER_SIZE = 64 * 1024

/**
 * Detects high-energy audio moments ("hit scenes") in local videos using [MediaExtractor].
 */
object HitSceneDetector {

    /**
     * Returns up to [topCount] start timestamps (in milliseconds) of the loudest 1-second
     * audio buckets, skipping the first 15 seconds and spacing results by at least [minGapSeconds].
     * Returns an empty list if the video has no audio track or cannot be read.
     */
    fun findHitScenes(
        context: Context,
        uri: Uri,
        topCount: Int = 5,
        minGapSeconds: Int = 30
    ): List<Long> {
        val bucketEnergies = extractSecondBuckets(context, uri)
        if (bucketEnergies.isEmpty()) return emptyList()

        // Sort candidate seconds by descending RMS energy, skipping the intro.
        val candidates = bucketEnergies.entries
            .filter { (second, _) -> second >= SKIP_FIRST_SECONDS }
            .sortedByDescending { it.value }

        val selectedSeconds = mutableListOf<Long>()
        for ((second, _) in candidates) {
            if (selectedSeconds.size >= topCount) break

            val isFarEnough = selectedSeconds.none { abs(it - second) < minGapSeconds }
            if (isFarEnough) {
                selectedSeconds.add(second)
            }
        }

        return selectedSeconds.sorted().map { it * 1000L }
    }

    private fun extractSecondBuckets(context: Context, uri: Uri): Map<Long, Double> {
        val extractor = MediaExtractor()
        val sumSquares = mutableMapOf<Long, Double>()
        val byteCounts = mutableMapOf<Long, Long>()

        try {
            extractor.setDataSource(context, uri, null)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            if (audioTrackIndex < 0) return emptyMap()

            extractor.selectTrack(audioTrackIndex)
            val buffer = ByteBuffer.allocate(SAMPLE_BUFFER_SIZE)

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val second = extractor.sampleTime / 1_000_000L
                val energy = computeBufferSquareSum(buffer, sampleSize)

                sumSquares[second] = (sumSquares[second] ?: 0.0) + energy
                byteCounts[second] = (byteCounts[second] ?: 0L) + sampleSize

                buffer.clear()
                extractor.advance()
            }
        } catch (_: Exception) {
            return emptyMap()
        } finally {
            extractor.release()
        }

        return sumSquares.mapValues { (second, totalSquare) ->
            val count = byteCounts[second] ?: 1L
            sqrt(totalSquare / count)
        }
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) {
                return i
            }
        }
        return -1
    }

    private fun computeBufferSquareSum(buffer: ByteBuffer, size: Int): Double {
        var sum = 0.0
        for (i in 0 until size) {
            val sample = buffer.get(i).toDouble()
            sum += sample * sample
        }
        return sum
    }
}
