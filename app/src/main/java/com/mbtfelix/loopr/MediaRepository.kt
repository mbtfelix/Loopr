package com.mbtfelix.loopr

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TEN_MINUTES_MS = 10 * 60 * 1000L

/**
 * Loads local videos and photos from [MediaStore] and builds a shuffled
 * list of [FeedItem]s for the vertical gallery.
 */
object MediaRepository {

    suspend fun loadFeedItems(
        context: Context,
        excludeScreenshots: Boolean = false,
        musicVibe: MusicVibe = MusicVibe.CALM_ONLY,
        allowedFormats: Set<String> = setOf("mp3")
    ): List<FeedItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<FeedItem>()
        items.addAll(queryVideos(context))

        val audioTracks = queryAudioTracks(context, allowedFormats, musicVibe)
        val reels = bundlePhotos(queryPhotos(context, excludeScreenshots)).map { reel ->
            val track = audioTracks.randomOrNull()
            reel.copy(
                musicUri = track?.first,
                musicTitle = track?.second
            )
        }
        items.addAll(reels)

        items.shuffled()
    }

    private fun queryVideos(context: Context): List<FeedItem> {
        val videos = mutableListOf<FeedItem>()
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.TITLE
        )

        context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val durationMs = cursor.getLong(durationCol)
                if (durationMs <= 0L) continue

                val title = cursor.getString(titleCol).orEmpty()
                val uri = ContentUris.withAppendedId(collection, id)
                if (durationMs < TEN_MINUTES_MS) {
                    videos.add(FeedItem.VideoClip(uri = uri, durationMs = durationMs, title = title))
                } else {
                    // Fast 20% offset so initial feed loading stays under 1 second.
                    val startTimeMs = (durationMs * 0.2).toLong()
                    videos.add(
                        FeedItem.MovieHighlight(
                            uri = uri,
                            startTimeMs = startTimeMs,
                            clipDurationMs = (3_000L..6_000L).random(),
                            fullDurationMs = durationMs,
                            title = title
                        )
                    )
                }
            }
        }

        return videos
    }

    suspend fun queryAllMp3Tracks(
        context: Context,
        allowedFormats: Set<String> = setOf("mp3")
    ): List<AudioTrack> = withContext(Dispatchers.IO) {
        if (allowedFormats.isEmpty()) return@withContext emptyList()

        val tracks = mutableListOf<AudioTrack>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val hasGenreCol = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (hasGenreCol) add(MediaStore.Audio.Media.GENRE)
        }.toTypedArray()

        context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val genreCol = if (hasGenreCol) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1

            while (cursor.moveToNext()) {
                val durationMs = cursor.getLong(durationCol)
                if (durationMs in 1L..14_999L) continue

                val mime = cursor.getString(mimeCol).orEmpty().lowercase()
                val name = cursor.getString(nameCol).orEmpty().lowercase()
                if (!matchesAllowedFormat(mime, name, allowedFormats)) continue

                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                tracks.add(
                    AudioTrack(
                        uri = uri,
                        title = cursor.getString(titleCol).orEmpty(),
                        artist = cursor.getString(artistCol).orEmpty(),
                        album = cursor.getString(albumCol).orEmpty(),
                        genre = if (genreCol >= 0) cursor.getString(genreCol) else null
                    )
                )
            }
        }

        tracks
    }

    private fun matchesAllowedFormat(
        mime: String,
        displayName: String,
        allowedFormats: Set<String>
    ): Boolean {
        for (format in allowedFormats) {
            val matched = when (format) {
                "mp3" -> mime == "audio/mpeg" || displayName.endsWith(".mp3")
                "m4a" -> mime == "audio/mp4" || mime == "audio/aac" || mime == "audio/x-m4a" ||
                    displayName.endsWith(".m4a") || displayName.endsWith(".aac")
                "flac" -> mime == "audio/flac" || mime == "audio/x-flac" || displayName.endsWith(".flac")
                "wav" -> mime == "audio/wav" || mime == "audio/x-wav" || displayName.endsWith(".wav")
                "ogg" -> mime == "audio/ogg" || mime == "audio/opus" ||
                    displayName.endsWith(".ogg") || displayName.endsWith(".opus")
                else -> false
            }
            if (matched) return true
        }
        return false
    }

    private suspend fun queryAudioTracks(
        context: Context,
        allowedFormats: Set<String>,
        musicVibe: MusicVibe
    ): List<Pair<Uri, String>> = queryAllMp3Tracks(context, allowedFormats)
        .filter { AudioMoodClassifier.matchesVibeFast(context, it, musicVibe) }
        .map { it.uri to it.title }

    private fun queryPhotos(
        context: Context,
        excludeScreenshots: Boolean = false
    ): List<PhotoEntry> {
        val photos = mutableListOf<PhotoEntry>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )

        context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                if (excludeScreenshots) {
                    val displayName = cursor.getString(nameCol).orEmpty()
                    val bucketName = cursor.getString(bucketCol).orEmpty()
                    val isScreenshot = displayName.contains("screenshot", ignoreCase = true) ||
                        displayName.contains("screenshort", ignoreCase = true) ||
                        bucketName.equals("Screenshots", ignoreCase = true)
                    if (isScreenshot) continue
                }

                val id = cursor.getLong(idCol)
                val dateTaken = cursor.getLong(dateTakenCol)
                val dateTakenMs = if (dateTaken > 0L) {
                    dateTaken
                } else {
                    cursor.getLong(dateAddedCol) * 1000L
                }

                val uri = ContentUris.withAppendedId(collection, id)
                photos.add(PhotoEntry(uri = uri, dateTakenMs = dateTakenMs))
            }
        }

        return photos
    }
}
