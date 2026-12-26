package com.mbtfelix.loopr

import android.net.Uri

/**
 * Represents a single item in Loopr's vertical gallery feed.
 */
sealed class FeedItem {
    abstract val title: String
    abstract val dateTakenMs: Long
    abstract val folderName: String
    abstract val locationName: String?

    /**
     * A short, standalone video clip played from start to finish.
     *
     * @property uri Content URI of the video file.
     * @property durationMs Total duration of the video in milliseconds.
     */
    data class VideoClip(
        val uri: Uri,
        val durationMs: Long,
        override val title: String = "",
        override val dateTakenMs: Long = 0L,
        override val folderName: String = "",
        override val locationName: String? = null
    ) : FeedItem()

    /**
     * A bounded highlight segment extracted from a longer video/movie.
     *
     * @property uri Content URI of the source video file.
     * @property startTimeMs Start offset of the highlight in milliseconds.
     * @property clipDurationMs Length of the highlight segment in milliseconds (default 5s).
     * @property fullDurationMs Total duration of the source video in milliseconds.
     */
    data class MovieHighlight(
        val uri: Uri,
        val startTimeMs: Long,
        val clipDurationMs: Long = 5_000L,
        val fullDurationMs: Long,
        override val title: String = "",
        override val dateTakenMs: Long = 0L,
        override val folderName: String = "",
        override val locationName: String? = null
    ) : FeedItem()

    /**
     * A slideshow reel composed of one or more photos.
     *
     * @property uris Ordered list of content URIs for the images in this reel.
     * @property slideDurationMs Display duration per photo in milliseconds (default 2.5s).
     * @property musicUri Optional background MP3 URI for this reel.
     * @property musicTitle Optional display title of the background MP3 track.
     */
    data class PhotoReel(
        val uris: List<Uri>,
        val slideDurationMs: Long = 2_500L,
        val musicUri: Uri? = null,
        val musicTitle: String? = null,
        override val title: String = "",
        override val dateTakenMs: Long = 0L,
        override val folderName: String = "",
        override val locationName: String? = null
    ) : FeedItem()
}
