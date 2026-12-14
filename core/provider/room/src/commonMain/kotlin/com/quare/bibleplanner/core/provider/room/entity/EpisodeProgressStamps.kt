package com.quare.bibleplanner.core.provider.room.entity

/*
 * Why: an episode is finished when it was last finished (heard to the end or marked as listened) after the reader
 * last marked it as not listened. Each stamp keeps the latest value it was given, so two devices that merge each
 * other's rows in any order end up with the same stamps, and the same isFinished; the server applies the same merge.
 */
internal fun EpisodeProgressEntity.withMergedStamps(
    finishedAt: Long?,
    unfinishedAt: Long?,
): EpisodeProgressEntity {
    val mergedFinishedAt = latestOf(
        first = finishedAtEpochMillis,
        second = finishedAt,
    )
    val mergedUnfinishedAt = latestOf(
        first = unfinishedAtEpochMillis,
        second = unfinishedAt,
    )
    return copy(
        isFinished = mergedFinishedAt != null && (mergedUnfinishedAt == null || mergedFinishedAt > mergedUnfinishedAt),
        finishedAtEpochMillis = mergedFinishedAt,
        unfinishedAtEpochMillis = mergedUnfinishedAt,
    )
}

private fun latestOf(
    first: Long?,
    second: Long?,
): Long? = listOfNotNull(
    first,
    second,
).maxOrNull()
