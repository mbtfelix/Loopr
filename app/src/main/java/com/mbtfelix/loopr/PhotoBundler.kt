package com.mbtfelix.loopr

import android.net.Uri

/**
 * Lightweight representation of a photo queried from MediaStore.
 *
 * @property uri Content URI of the image.
 * @property dateTakenMs Timestamp when the photo was taken, in milliseconds.
 */
data class PhotoEntry(
    val uri: Uri,
    val dateTakenMs: Long
)

/**
 * Groups chronologically sorted photos into [FeedItem.PhotoReel]s.
 *
 * Consecutive photos taken within [windowMs] of the previous photo are
 * bundled together, up to [maxPerReel] photos per reel.
 */
fun bundlePhotos(
    photos: List<PhotoEntry>,
    windowMs: Long = 2 * 60 * 60 * 1000L,
    maxPerReel: Int = 5
): List<FeedItem.PhotoReel> {
    if (photos.isEmpty()) return emptyList()

    val sorted = photos.sortedBy { it.dateTakenMs }
    val reels = mutableListOf<FeedItem.PhotoReel>()

    val currentGroup = mutableListOf<Uri>()
    var lastTimeMs = sorted.first().dateTakenMs

    for (photo in sorted) {
        val withinWindow = (photo.dateTakenMs - lastTimeMs) <= windowMs
        val hasRoom = currentGroup.size < maxPerReel

        if (currentGroup.isEmpty() || (withinWindow && hasRoom)) {
            currentGroup.add(photo.uri)
        } else {
            reels.add(FeedItem.PhotoReel(uris = currentGroup.toList()))
            currentGroup.clear()
            currentGroup.add(photo.uri)
        }

        lastTimeMs = photo.dateTakenMs
    }

    if (currentGroup.isNotEmpty()) {
        reels.add(FeedItem.PhotoReel(uris = currentGroup.toList()))
    }

    return reels
}
