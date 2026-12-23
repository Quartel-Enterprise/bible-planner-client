package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.PhoneApprovalResult

// Why: each platform has its own channel to the paired phone, the Data Layer on Wear OS.
fun interface RequestPhoneApproval {
    suspend operator fun invoke(code: String): PhoneApprovalResult
}
