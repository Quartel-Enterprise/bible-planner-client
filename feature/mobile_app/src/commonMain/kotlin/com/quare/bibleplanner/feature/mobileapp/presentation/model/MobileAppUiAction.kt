package com.quare.bibleplanner.feature.mobileapp.presentation.model

sealed interface MobileAppUiAction {
    data class OpenLink(
        val url: String,
    ) : MobileAppUiAction
}
