package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.BookDataModel

/*
 * Why: when the last of the book's chapters was read, null while one isn't. It is the same on every device, as each
 * chapter's time is synced with it. A chapter read before the times were kept counts as the oldest until the first
 * sign-in gives it one, and a finale seen before that plays once more.
 */
internal fun BookDataModel.getCompletedAtOrNull(): Long? =
    if (chapters.isNotEmpty() && chapters.all { it.isRead }) chapters.maxOf { it.readUpdatedAt ?: 0L } else null
