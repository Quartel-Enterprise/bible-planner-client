package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.feature.accountdetails.presentation.model.LoginMethod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

// Why: the day and the time of the last login, and the day the account is from, are null when they aren't known.
@Serializable
internal data class AccountInfoState(
    val loginMethod: LoginMethod,
    val lastLoginDay: RelativeTimeState?,
    val lastLoginTime: LocalTime?,
    val createdOn: LocalDate?,
)
