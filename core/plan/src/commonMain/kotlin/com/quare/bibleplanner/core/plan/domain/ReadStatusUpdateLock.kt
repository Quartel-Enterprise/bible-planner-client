package com.quare.bibleplanner.core.plan.domain

import kotlinx.coroutines.sync.Mutex

/*
 * Why: a day already in the state asked for is left alone, so two quick taps (read, then unread) must not overlap: the
 * second would still see the day unread and be taken for a repeated mark. One instance is shared by every update.
 */
class ReadStatusUpdateLock {
    val mutex = Mutex()
}
