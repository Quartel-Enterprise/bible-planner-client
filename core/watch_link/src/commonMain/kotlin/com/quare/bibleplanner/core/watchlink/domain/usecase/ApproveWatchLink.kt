package com.quare.bibleplanner.core.watchlink.domain.usecase

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult

fun interface ApproveWatchLink {
    suspend operator fun invoke(code: String): WatchLinkApprovalResult
}
