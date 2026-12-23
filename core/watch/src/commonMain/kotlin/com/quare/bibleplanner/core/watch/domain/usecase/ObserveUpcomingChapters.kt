package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.ChapterRef
import kotlinx.coroutines.flow.Flow

// Why: the chapters of the day to read and of the next one, so both can be read with no connection.
fun interface ObserveUpcomingChapters {
    operator fun invoke(): Flow<List<ChapterRef>>
}
