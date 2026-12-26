package com.mbtfelix.loopr

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.nio.ByteOrder
import kotlin.math.sqrt

data class AudioTrack(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String?
)

enum class MusicVibe(val label: String) {
    CALM_ONLY("Calm Only"),
    ALL("All"),
    INTENSE_ONLY("Intense")
}

/**
 * Classifies local MP3 tracks as calm or intense using metadata keywords
 * and a cached PCM RMS energy fallback via [MediaExtractor] + [MediaCodec].
 */
object AudioMoodClassifier {

    private const val ENERGY_PREFS = "loopr_audio_energy"
    private const val INTENSE_RMS_THRESHOLD = 0.28f

    private val intenseKeywords = listOf(
        "metal", "rock", "punk", "hardcore", "heavy", "phonk", "dubstep",
        "edm", "bass", "trap", "scream", "grunge", "thrash", "death", "nu-metal"
    )

    private val calmKeywords = listOf(
        "lofi", "lo-fi", "ambient", "piano", "acoustic", "calm", "chill",
        "soft", "sleep", "study", "jazz", "classical", "indie", "sad",
        "rain", "instrumental", "slow"
    )

    fun isIntenseTrack(
        title: String,
        artist: String,
        album: String,
        genre: String?
    ): Boolean {
        val combined = "$title $artist $album ${genre.orEmpty()}".lowercase()
        return intenseKeywords.any { combined.contains(it) }
    }

    private fun isCalmTrack(
        title: String,
        artist: String,
        album: String,
        genre: String?
    ): Boolean {
        val combined = "$title $artist $album ${genre.orEmpty()}".lowercase()
        return calmKeywords.any { combined.contains(it) }
    }

    /**
     * Fast, non-blocking vibe check using only metadata keywords and already-cached
     * RMS scores in SharedPreferences. Never decodes audio on startup.
     */
    fun matchesVibeFast(
        context: Context,
        track: AudioTrack,
        vibe: MusicVibe
    ): Boolean {
        if (vibe == MusicVibe.ALL) return true

        val intenseByKeyword = isIntenseTrack(track.title, track.artist, track.album, track.genre)
        val calmByKeyword = isCalmTrack(track.title, track.artist, track.album, track.genre)

        val isIntense = when {
            intenseByKeyword -> true
            calmByKeyword -> false
            else -> {
                val prefs = context.getSharedPreferences(ENERGY_PREFS, Context.MODE_PRIVATE)
                val cacheKey = track.uri.toString()
                if (prefs.contains(cacheKey)) {
                    prefs.getFloat(cacheKey, 0f) > INTENSE_RMS_THRESHOLD
                } else {
                    false
                }
            }
        }

        return when (vibe) {
            MusicVibe.CALM_ONLY -> !isIntense
            MusicVibe.INTENSE_ONLY -> isIntense
            MusicVibe.ALL -> true
        }
    }

    /**
     * Slowly measures RMS energy for untagged, uncached MP3s in the background,
     * yielding between tracks so UI and scrolling stay responsive.
     */
    suspend fun scanUncachedTracksInBackground(
        context: Context,
        tracks: List<AudioTrack>
    ) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(ENERGY_PREFS, Context.MODE_PRIVATE)
        for (track in tracks) {
            val hasKeyword = isIntenseTrack(track.title, track.artist, track.album, track.genre) ||
                isCalmTrack(track.title, track.artist, track.album, track.genre)
            if (hasKeyword || prefs.contains(track.uri.toString())) continue

            measureEnergy(context, track.uri)
            yield()
        }
    }

    /**
     * Decodes a short (~2-3s) PCM sample from the middle of the MP3 and returns
     * its average RMS amplitude in 0f..1f, cached in SharedPreferences per URI.
     */
    suspend fun measureEnergy(context: Context, uri: Uri): Float = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(ENERGY_PREFS, Context.MODE_PRIVATE)
        val cacheKey = uri.toString()
        if (prefs.contains(cacheKey)) {
            return@withContext prefs.getFloat(cacheKey, 0f)
        }

        var rmsResult = 0f
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(context, uri, null)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    audioTrack = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrack < 0 || format == null) return@withContext 0f

            extractor.selectTrack(audioTrack)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            if (durationUs > 6_000_000L) {
                extractor.seekTo(durationUs / 2L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext 0f
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var totalSquare = 0.0
            var sampleCount = 0L
            var inputDone = false
            var decodedFrames = 0

            // Decode up to ~60 output frames (~2-3 seconds) for fast classification.
            while (decodedFrames < 60) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex) ?: continue
                        val sampleSize = extractor.readSampleData(inBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIndex >= 0) {
                    val outBuffer = codec.getOutputBuffer(outIndex)
                    if (outBuffer != null && bufferInfo.size > 0) {
                        outBuffer.position(bufferInfo.offset)
                        outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuffer = outBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (shortBuffer.hasRemaining()) {
                            val normalized = shortBuffer.get() / 32768.0
                            totalSquare += normalized * normalized
                            sampleCount++
                        }
                        decodedFrames++
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                } else if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }

            if (sampleCount > 0L) {
                rmsResult = sqrt(totalSquare / sampleCount).toFloat().coerceIn(0f, 1f)
            }
        } catch (_: Exception) {
            rmsResult = 0f
        } finally {
            try {
                codec?.stop()
                codec?.release()
            } catch (_: Exception) {
            }
            extractor.release()
        }

        prefs.edit().putFloat(cacheKey, rmsResult).apply()
        rmsResult
    }
}
