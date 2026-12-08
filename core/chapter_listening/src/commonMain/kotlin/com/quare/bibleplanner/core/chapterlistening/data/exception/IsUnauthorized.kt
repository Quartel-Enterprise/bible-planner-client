package com.quare.bibleplanner.core.chapterlistening.data.exception

import com.quare.bibleplanner.core.provider.supabase.isUnauthorized
import io.github.jan.supabase.exceptions.RestException

private const val UNAUTHORIZED_STATUS = 401

internal fun Throwable.isUnauthorized(): Boolean = when (this) {
    is RestException -> isUnauthorized
    is ChapterAudioDownloadException -> statusCode == UNAUTHORIZED_STATUS
    else -> false
}
