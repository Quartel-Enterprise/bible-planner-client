package com.quare.bibleplanner.core.chapterlistening.data.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel

// Why: the status is null when the server couldn't say, which whoever waited for the answer has to know too.
internal data class AccountStatusAnswerModel(
    val userId: String,
    val status: ListeningDayStatusModel?,
)
