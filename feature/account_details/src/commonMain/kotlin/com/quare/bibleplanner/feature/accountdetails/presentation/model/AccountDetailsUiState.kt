package com.quare.bibleplanner.feature.accountdetails.presentation.model

import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import software.quare.loadable.Loadable

data class AccountDetailsUiState(
    val profile: Loadable<UserProfile?>,
    val accountInfo: Loadable<AccountInfo?>,
    val devices: Loadable<List<DeviceUiModel>>,
    val isDevicesExpanded: Boolean,
)
