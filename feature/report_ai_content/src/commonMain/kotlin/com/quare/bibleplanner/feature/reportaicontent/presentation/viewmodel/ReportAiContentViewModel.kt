package com.quare.bibleplanner.feature.reportaicontent.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import bibleplanner.feature.report_ai_content.generated.strings.BundledStrings
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.SendAiContentReport
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.LoadReportReference
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.ReportMailtoFactory
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiAction
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiEvent
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReportAiContentViewModel internal constructor(
    private val sendReport: SendAiContentReport,
    private val loadReference: LoadReportReference,
    private val mailtoFactory: ReportMailtoFactory,
    private val appSnackbarController: AppSnackbarController,
    private val applicationScope: ApplicationScope,
    private val navigator: Navigator,
    private val route: ReportAiContentNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<ReportAiContentUiEvent>(trackEvent) {
    val uiState: StateFlow<ReportAiContentUiState>
        field = MutableStateFlow<ReportAiContentUiState>(
            ReportAiContentUiState(
                source = route.source,
                reference = route.reference,
                content = route.content,
                selectedReason = null,
                comment = "",
                isSending = false,
                failure = null,
            ),
        )

    val uiAction: SharedFlow<ReportAiContentUiAction>
        field = MutableSharedFlow<ReportAiContentUiAction>()

    val stateWatcher: FlowWatcher<ReportAiContentUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ReportAiContentUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val sourceParams: Map<String, Any> = mapOf(AnalyticsParams.SOURCE to route.source.key)

    override fun handleEvent(event: ReportAiContentUiEvent) {
        when (event) {
            is ReportAiContentUiEvent.OnReasonClick -> onReasonClick(event.reason)
            is ReportAiContentUiEvent.OnCommentChanged -> onCommentChanged(event.text)
            ReportAiContentUiEvent.OnSendClick -> onSendClick()
            ReportAiContentUiEvent.OnLoginClick -> onLoginClick()
            ReportAiContentUiEvent.OnWriteToSupportClick -> onWriteToSupportClick()
            ReportAiContentUiEvent.OnCopyAddressClick -> onCopyAddressClick()
            ReportAiContentUiEvent.OnDismiss -> onDismiss()
        }
    }

    // Why: the report on its way already has its comment, so what the field sends meanwhile would be lost unsaid.
    private fun onCommentChanged(text: String) {
        if (uiState.value.isSending) return
        uiState.update { it.copy(comment = text.take(ReportAiContentUiState.MAX_COMMENT_LENGTH)) }
    }

    private fun onReasonClick(reason: AiContentReportReason) {
        if (uiState.value.isSending) return
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_REASON_SELECTED,
            params = sourceParams + mapOf(AnalyticsParams.REASON to reason.key),
        )
        uiState.update { it.copy(selectedReason = reason) }
    }

    private fun onSendClick() {
        val state = uiState.value
        val reason = state.selectedReason ?: return
        if (!state.canSend) return
        uiState.update {
            it.copy(
                isSending = true,
                failure = null,
            )
        }
        // Why: outlives this screen, since a report already on its way is still stored and has to be remembered as sent.
        applicationScope.launch {
            val result = sendReport(
                AiContentReportModel(
                    source = route.source,
                    reference = loadReference(route.reference),
                    content = route.content,
                    reason = reason,
                    comment = state.comment,
                ),
            )
            when (result) {
                AiContentReportResult.Sent -> onSent(reason)
                is AiContentReportResult.Failed -> onFailed(result.failure)
            }
        }
    }

    private fun onSent(reason: AiContentReportReason) {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_SENT,
            params = sourceParams + mapOf(AnalyticsParams.REASON to reason.key),
        )
        // Why: through the app's queue, since this screen closes before the message shows.
        appSnackbarController.show(
            AppSnackbarMessage.Resource(
                key = SENT_MESSAGE_KEY,
                loadText = { BundledStrings.report_ai_content_sent.read() },
                isDismissible = false,
            ),
        )
        navigator.close(route)
    }

    private fun onFailed(failure: AiContentReportFailure) {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_FAILED,
            params = sourceParams + mapOf(AnalyticsParams.REASON to failure.toAnalyticsValue()),
        )
        uiState.update {
            it.copy(
                isSending = false,
                failure = failure,
            )
        }
    }

    // Why: the login opens over this screen, and closing it leaves the report ready to be sent again.
    private fun onLoginClick() {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_LOGIN_CLICKED,
            params = sourceParams,
        )
        uiState.update { it.copy(failure = null) }
        navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
    }

    private fun onCopyAddressClick() {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_COPIED,
            params = sourceParams,
        )
        emitAction(ReportAiContentUiAction.CopyAddress(SupportContact.EMAIL))
    }

    private fun emitAction(action: ReportAiContentUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    private fun onWriteToSupportClick() {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_OPENED,
            params = sourceParams,
        )
        viewModelScope.launch {
            uiAction.emit(
                ReportAiContentUiAction.OpenEmail(
                    mailto = mailtoFactory.create(uiState.value),
                    address = SupportContact.EMAIL,
                ),
            )
        }
    }

    private fun onDismiss() {
        trackEvent(
            name = AnalyticsEventNames.AI_CONTENT_REPORT_DISMISSED,
            params = sourceParams,
        )
        navigator.navigateBackFrom(route)
    }

    private fun AiContentReportFailure.toAnalyticsValue(): String = when (this) {
        AiContentReportFailure.NoConnection -> "offline"
        is AiContentReportFailure.LimitReached -> "limit_reached"
        AiContentReportFailure.SessionEnded -> "session_ended"
        AiContentReportFailure.Unavailable -> "unavailable"
    }

    private companion object {
        const val SENT_MESSAGE_KEY = "report_ai_content_sent"
    }
}
