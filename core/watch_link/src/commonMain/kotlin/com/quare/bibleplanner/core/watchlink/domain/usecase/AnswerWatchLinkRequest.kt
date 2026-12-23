package com.quare.bibleplanner.core.watchlink.domain.usecase

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneAnswerModel

// Why: the paired watch asks the phone directly, so nobody types a code. The app may be in the background or closed.
fun interface AnswerWatchLinkRequest {
    suspend operator fun invoke(code: String): WatchLinkPhoneAnswerModel
}
