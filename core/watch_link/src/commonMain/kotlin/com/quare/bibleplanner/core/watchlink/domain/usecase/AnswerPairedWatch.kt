package com.quare.bibleplanner.core.watchlink.domain.usecase

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply

fun interface AnswerPairedWatch {
    suspend operator fun invoke(code: String): WatchLinkPhoneReply
}
