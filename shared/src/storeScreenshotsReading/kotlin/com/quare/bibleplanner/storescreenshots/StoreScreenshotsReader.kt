package com.quare.bibleplanner.storescreenshots

/*
 * Why: who the sample reading belongs to. The captures show someone weeks into the plan. The store video asks who
 * stopped halfway, so it shows someone starting again, whose whole day (reading, study, chat, listening) is Genesis.
 * The Wear OS watch of Play's listing and the README (WearPlayArtCaptures in :wearApp, which can't see this) reads as
 * many days as WEEKS_IN.
 */
internal enum class StoreScreenshotsReader(
    val readDays: Int,
) {
    WEEKS_IN(readDays = 108),
    FIRST_DAY(readDays = 0),
}
