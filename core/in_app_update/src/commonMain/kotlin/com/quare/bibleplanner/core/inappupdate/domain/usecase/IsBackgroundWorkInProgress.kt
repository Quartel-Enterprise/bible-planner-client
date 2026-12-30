package com.quare.bibleplanner.core.inappupdate.domain.usecase

fun interface IsBackgroundWorkInProgress {
    operator fun invoke(): Boolean
}
