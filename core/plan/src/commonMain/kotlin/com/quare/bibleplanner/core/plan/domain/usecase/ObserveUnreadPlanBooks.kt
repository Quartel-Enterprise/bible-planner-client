package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

/*
 * Why: the books of the first day left to read in the plan the person follows, the day a late reader goes on from, not
 * today's. Empty until something was read, since every plan opens with the same book, and once the plan is done.
 */
fun interface ObserveUnreadPlanBooks {
    operator fun invoke(): Flow<List<BookId>>
}
