package com.quare.bibleplanner.feature.testertools.presentation.model

sealed interface TesterToolsUiAction {
    data class ShowMessage(
        val message: TesterToolsMessage,
    ) : TesterToolsUiAction
}
