package com.quare.bibleplanner.core.watch.domain.usecase

import kotlinx.coroutines.flow.Flow

// Why: null while the watch is online, when a mark that is still pending is about to leave and needs no notice.
fun interface ObserveQueuedMarks {
    operator fun invoke(): Flow<Int?>
}
