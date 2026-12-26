package com.mbtfelix.loopr

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Generates deterministic, natural-sounding offline captions for [FeedItem]s
 * without AI or external servers, safely handling missing date or location data.
 */
object CaptionGenerator {

    fun generateCaption(item: FeedItem): String {
        val place = item.locationName?.trim()?.takeIf { it.isNotEmpty() }
            ?: item.folderName.trim().takeIf { it.isNotEmpty() }
        val hasDate = item.dateTakenMs > 0L

        val templates = mutableListOf<String>()

        if (hasDate) {
            val cal = Calendar.getInstance().apply { timeInMillis = item.dateTakenMs }
            val date = Date(item.dateTakenMs)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val monthName = SimpleDateFormat("MMMM", Locale.US).format(date)
            val shortMonth = SimpleDateFormat("MMM", Locale.US).format(date)
            val year = cal.get(Calendar.YEAR).toString()

            val fullDate = "$monthName ${formatOrdinalDay(day)}, $year"
            val shortDate = "$shortMonth $day, $year"
            val monthYear = "$monthName $year"
            val dayOfWeek = SimpleDateFormat("EEEE", Locale.US).format(date)
            val season = resolveSeason(cal.get(Calendar.MONTH))
            val relativeTime = formatRelativeTime(item.dateTakenMs)
            val timeOfDay = resolveTimeOfDay(cal.get(Calendar.HOUR_OF_DAY))

            if (place != null) {
                // Scenario A: place != null && hasDate (40 sentences)
                templates.addAll(
                    listOf(
                        "Taken on $fullDate, in $place.",
                        "Somewhere in $place on $fullDate.",
                        "Captured in $place — $monthYear.",
                        "A quiet $timeOfDay in $place.",
                        "Back in $place ($relativeTime).",
                        "From that $timeOfDay in $place.",
                        "$place memories, $fullDate.",
                        "Saved from $place on $fullDate.",
                        "Flashback to $place, $monthYear.",
                        "Out and about in $place • $fullDate.",
                        "Just a $timeOfDay in $place back in $monthYear.",
                        "Remember this $timeOfDay in $place?",
                        "$place looked good on $fullDate.",
                        "Time flies — $place was $relativeTime.",
                        "Caught this in $place, $shortDate.",
                        "A slice of $place from $monthYear.",
                        "Living in $place • $relativeTime.",
                        "Archive entry: $place, $shortDate.",
                        "$place, $fullDate. Good times.",
                        "From a $timeOfDay walk in $place ($monthYear).",
                        "One random $dayOfWeek in $place.",
                        "That $season $timeOfDay in $place.",
                        "Wished I stayed longer in $place — $shortDate.",
                        "$place hit different back in $year.",
                        "Mental postcard from $place, $monthYear.",
                        "No filter needed for $place on $fullDate.",
                        "Scrolled past this $place gem from $relativeTime.",
                        "Spent a good $timeOfDay around $place ($shortDate).",
                        "Checking back in on $place, $year.",
                        "Little corner of $place • $monthYear.",
                        "$dayOfWeek vibes in $place, $fullDate.",
                        "Forgot how good $place looked in $season.",
                        "Still remember the mood in $place on $shortDate.",
                        "Camera roll gold from $place ($relativeTime).",
                        "Just passing through $place • $fullDate.",
                        "A $season throwback to $place.",
                        "$place archive, $fullDate.",
                        "Quietly snapped in $place on a $dayOfWeek.",
                        "From the $year $place chapter.",
                        "Good energy in $place back in $monthYear."
                    )
                )
            } else {
                // Scenario C: place == null && hasDate (40 sentences)
                templates.addAll(
                    listOf(
                        "Taken on $fullDate.",
                        "$fullDate. Good times.",
                        "A $timeOfDay snapshot from $monthYear.",
                        "Recorded on a $timeOfDay back in $monthYear.",
                        "Remember $fullDate?",
                        "Time flies — this was $relativeTime.",
                        "Dug this up from $relativeTime.",
                        "Just a random $timeOfDay on $fullDate.",
                        "Throwing it back to $fullDate.",
                        "Living in the moment — $fullDate.",
                        "Archived from $monthYear.",
                        "$relativeTime already.",
                        "Still hits different — $fullDate.",
                        "A slice of $monthYear.",
                        "From the vault: $fullDate.",
                        "Late scroll find from $monthYear.",
                        "A quiet $timeOfDay from $shortDate.",
                        "Captured $relativeTime.",
                        "Somewhere back in $monthYear.",
                        "That $timeOfDay on $shortDate.",
                        "One random $dayOfWeek in $year.",
                        "Good $season energy from $monthYear.",
                        "Mental snapshot: $fullDate.",
                        "Feels like $shortDate was last week.",
                        "Back when it was $monthYear.",
                        "Proof I was awake on a $dayOfWeek $timeOfDay.",
                        "$season vibes, $year.",
                        "A little $dayOfWeek memory from $shortDate.",
                        "Unedited from $fullDate.",
                        "Hard to believe that was $relativeTime.",
                        "Just a moment from $year.",
                        "Timestamp says $fullDate.",
                        "$dayOfWeek archive • $monthYear.",
                        "Found in the $year time capsule.",
                        "Peak $season mood, $monthYear.",
                        "Quietly saved on $shortDate.",
                        "Nothing fancy, just $fullDate.",
                        "Old $timeOfDay energy from $relativeTime.",
                        "From a $dayOfWeek worth remembering ($shortDate).",
                        "Saved back in $monthYear."
                    )
                )
            }

            // Media-type bonus templates when hasDate == true
            addMediaBonusTemplates(
                templates = templates,
                item = item,
                place = place,
                fullDate = fullDate,
                shortDate = shortDate,
                monthYear = monthYear,
                dayOfWeek = dayOfWeek,
                timeOfDay = timeOfDay,
                relativeTime = relativeTime
            )
        } else {
            if (place != null) {
                // Scenario B: place != null && !hasDate (30 sentences)
                templates.addAll(
                    listOf(
                        "Saved from $place.",
                        "Somewhere in $place.",
                        "A moment from $place.",
                        "Found this in $place.",
                        "Memories tucked away in $place.",
                        "From the $place folder.",
                        "Straight out of $place.",
                        "A quiet frame from $place.",
                        "Still holding onto this $place find.",
                        "Throwback from $place.",
                        "Back to $place for a second.",
                        "Pulled from $place.",
                        "Nothing beats a random $place find.",
                        "Little piece of $place.",
                        "Unfiltered from $place.",
                        "Random stop in $place.",
                        "$place vibes only.",
                        "Found deep inside $place.",
                        "Kept this one from $place.",
                        "Just another frame out of $place.",
                        "Good times around $place.",
                        "$place deserves a spot on the feed.",
                        "Classic $place energy.",
                        "Archived under $place.",
                        "Snapshot straight from $place.",
                        "Not sure when, definitely $place.",
                        "A slice of $place.",
                        "Living rent-free in $place.",
                        "Quiet corner of $place.",
                        "Tucked inside $place storage."
                    )
                )
            } else {
                // Scenario D: place == null && !hasDate (35 sentences)
                templates.addAll(
                    listOf(
                        "From the gallery vault.",
                        "A random moment worth keeping.",
                        "Still holds up.",
                        "Dug this out of storage.",
                        "Forgotten gem.",
                        "One from the archives.",
                        "Worth a second look.",
                        "Saved for a reason.",
                        "Unfiltered memory.",
                        "A quiet little find.",
                        "Keeping this one around.",
                        "No date needed for this one.",
                        "Just scrolling through old vibes.",
                        "Pulled straight from the archive.",
                        "A favorite that stayed.",
                        "Forgot I even had this.",
                        "Gallery shuffle winner.",
                        "Random pick from local storage.",
                        "Zero context, good vibes.",
                        "Sometimes the old ones hit best.",
                        "Buried deep in the camera roll.",
                        "Still glad I didn't delete this.",
                        "Just a vibe.",
                        "Timeless little frame.",
                        "Found while digging through files.",
                        "No algorithm needed for this one.",
                        "Pure offline memory.",
                        "Kept it for a rainy day.",
                        "The kind of find you pause on.",
                        "Undated classic.",
                        "Stumbled across this again.",
                        "A breather from the usual feed.",
                        "Still looks good.",
                        "Resurfaced from deep storage.",
                        "Randomly blessed by the shuffle."
                    )
                )
            }

            // Media-type bonus templates when hasDate == false
            addMediaBonusTemplates(
                templates = templates,
                item = item,
                place = place,
                fullDate = null,
                shortDate = null,
                monthYear = null,
                dayOfWeek = null,
                timeOfDay = null,
                relativeTime = null
            )
        }

        val key = when (item) {
            is FeedItem.VideoClip -> "vid_${item.uri}"
            is FeedItem.MovieHighlight -> "hl_${item.uri}_${item.startTimeMs}"
            is FeedItem.PhotoReel -> "reel_${item.uris.firstOrNull()}"
        }
        return templates[abs(key.hashCode()) % templates.size]
    }

    private fun addMediaBonusTemplates(
        templates: MutableList<String>,
        item: FeedItem,
        place: String?,
        fullDate: String?,
        shortDate: String?,
        monthYear: String?,
        dayOfWeek: String?,
        timeOfDay: String?,
        relativeTime: String?
    ) {
        when (item) {
            is FeedItem.PhotoReel -> {
                val count = item.uris.size
                templates.addAll(
                    listOf(
                        "$count frames bundled together.",
                        "A quick $count-photo roll.",
                        "Slide through these $count shots.",
                        "Mini dump — $count photos.",
                        "Swipe through $count keepers.",
                        "$count snapshots, one vibe.",
                        "Little carousel straight from storage.",
                        "Bundled $count moments together."
                    )
                )
                if (fullDate != null && shortDate != null && monthYear != null &&
                    timeOfDay != null && relativeTime != null
                ) {
                    templates.addAll(
                        listOf(
                            "$count frames from $fullDate.",
                            "A handful of shots from $monthYear.",
                            "Quick recap of $fullDate.",
                            "Keeping these $count memories from $shortDate.",
                            "$count photos from that $timeOfDay.",
                            "Roll of $count • $relativeTime."
                        )
                    )
                }
                if (place != null) {
                    templates.addAll(
                        listOf(
                            "A mini dump from $place.",
                            "Collected from $place • $count photos.",
                            "Slide through $place.",
                            "$count frames out of $place."
                        )
                    )
                }
            }
            is FeedItem.MovieHighlight -> {
                val secs = item.clipDurationMs / 1000L
                templates.addAll(
                    listOf(
                        "Best ${secs}s from this clip.",
                        "The moment that stood out.",
                        "Watch this part again.",
                        "Saved a ${secs}s peak.",
                        "Highlight worth replaying.",
                        "Skip to the good part.",
                        "Just $secs seconds of pure energy.",
                        "Picked the loud part for you."
                    )
                )
                if (fullDate != null && monthYear != null && relativeTime != null) {
                    templates.addAll(
                        listOf(
                            "Highlight saved from $fullDate.",
                            "Peak moment from $monthYear.",
                            "Top ${secs}s from $relativeTime."
                        )
                    )
                }
                if (place != null) {
                    templates.addAll(
                        listOf(
                            "Replay this part from $place.",
                            "Peak scene tucked inside $place."
                        )
                    )
                }
            }
            is FeedItem.VideoClip -> {
                templates.addAll(
                    listOf(
                        "Caught on camera.",
                        "Raw footage from the vault.",
                        "Quick clip worth replaying.",
                        "Good moment caught in motion.",
                        "Short and sweet.",
                        "Press replay on this one.",
                        "Unedited clip straight from storage.",
                        "Still hits when it plays."
                    )
                )
                if (fullDate != null && monthYear != null && relativeTime != null &&
                    dayOfWeek != null && timeOfDay != null
                ) {
                    templates.addAll(
                        listOf(
                            "Caught on camera — $fullDate.",
                            "Quick clip from $monthYear.",
                            "Good moment from $relativeTime.",
                            "Recorded on a $dayOfWeek $timeOfDay."
                        )
                    )
                }
                if (place != null) {
                    templates.addAll(
                        listOf(
                            "Unfiltered clip from $place.",
                            "Motion captured in $place."
                        )
                    )
                }
            }
        }
    }

    private fun formatOrdinalDay(day: Int): String {
        if (day in 11..13) return "${day}th"
        return when (day % 10) {
            1 -> "${day}st"
            2 -> "${day}nd"
            3 -> "${day}rd"
            else -> "${day}th"
        }
    }

    private fun resolveSeason(monthZeroBased: Int): String = when (monthZeroBased) {
        Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> "winter"
        Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> "spring"
        Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> "summer"
        else -> "autumn"
    }

    private fun resolveTimeOfDay(hour24: Int): String = when (hour24) {
        in 5..7 -> "early morning"
        in 8..11 -> "morning"
        in 12..13 -> "midday"
        in 14..16 -> "afternoon"
        in 17..18 -> "golden evening"
        in 19..20 -> "evening"
        in 21..23 -> "night"
        else -> "late night"
    }

    private fun formatRelativeTime(timestampMs: Long): String {
        val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val days = diffMs / (24L * 60L * 60L * 1000L)
        return when {
            days < 1L -> "today"
            days == 1L -> "yesterday"
            days < 7L -> "$days days ago"
            days < 30L -> {
                val weeks = (days / 7L).coerceAtLeast(1L)
                if (weeks == 1L) "last week" else "$weeks weeks ago"
            }
            days < 365L -> {
                val months = (days / 30L).coerceAtLeast(1L)
                if (months == 1L) "last month" else "$months months ago"
            }
            else -> {
                val years = (days / 365L).coerceAtLeast(1L)
                if (years == 1L) "last year" else "$years years ago"
            }
        }
    }
}
