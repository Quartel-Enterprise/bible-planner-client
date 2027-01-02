package com.quare.bibleplanner.core.daystudy.data.exception

internal class StudyStreamStalledException(
    cause: Throwable,
) : Exception("Study stream stalled without events", cause)
