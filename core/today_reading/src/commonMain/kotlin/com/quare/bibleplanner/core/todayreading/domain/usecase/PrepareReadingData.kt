package com.quare.bibleplanner.core.todayreading.domain.usecase

/*
 * Why: a widget may be placed, and tapped, before the app is ever opened (or opened since an update), which is when the
 * books and the plan's start date are written. A day can only be drawn and marked over them.
 */
fun interface PrepareReadingData {
    suspend operator fun invoke()
}
