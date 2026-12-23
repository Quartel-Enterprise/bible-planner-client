package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink

internal class ApproveWatchLinkUseCase(
    private val repository: WatchLinkRepository,
) : ApproveWatchLink {
    override suspend fun invoke(code: String): WatchLinkApprovalResult = repository.fetchApproval(code)
}
