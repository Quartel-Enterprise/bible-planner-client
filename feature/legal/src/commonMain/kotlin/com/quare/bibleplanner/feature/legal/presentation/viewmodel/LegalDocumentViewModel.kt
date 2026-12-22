package com.quare.bibleplanner.feature.legal.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.usecase.ObserveLegalDocument
import com.quare.bibleplanner.core.legal.domain.usecase.RefreshLegalDocument
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiEvent
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/*
 * Why: the Privacy Policy and the Terms of Service drawn by the app itself, from the Markdown the site's own pages are
 * made of, so the text is written once. The text the device last saved (usually at launch) shows at once, offline too,
 * while the site is asked for a newer one; only a device that never saved it and can't download it shows the failure.
 */
class LegalDocumentViewModel internal constructor(
    private val route: LegalDocumentNavRoute,
    private val navigator: Navigator,
    private val appBackStack: AppBackStack,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val observeLegalDocument: ObserveLegalDocument,
    private val refreshLegalDocument: RefreshLegalDocument,
    trackEvent: TrackEvent,
) : TrackedViewModel<LegalDocumentUiEvent>(trackEvent) {
    val uiState: StateFlow<LegalDocumentUiState>
        field = MutableStateFlow(
            LegalDocumentUiState(
                page = route.page,
                document = null,
                hasLoadFailed = false,
                focusedBlockIndex = null,
            ),
        )

    val uiAction: SharedFlow<LegalDocumentUiAction>
        field = MutableSharedFlow<LegalDocumentUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<LegalDocumentUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<LegalDocumentUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private var retryJob: Job? = null

    init {
        observeDocument()
    }

    override fun handleEvent(event: LegalDocumentUiEvent) {
        when (event) {
            LegalDocumentUiEvent.OnBackClicked -> {
                trackEvent(
                    name = AnalyticsEventNames.LEGAL_DOCUMENT_BACK_CLICKED,
                    params = mapOf(AnalyticsParams.PAGE to route.page.slug),
                )
                navigator.navigateBackFrom(route)
            }

            LegalDocumentUiEvent.OnRetryClicked -> retry()

            is LegalDocumentUiEvent.OnLinkClicked -> openLink(event.link)
        }
    }

    // Why: the app's language can change under an open text (another device's synced choice), which then follows it.
    private fun observeDocument() {
        viewModelScope.launch {
            getAppLanguageFlow().distinctUntilChanged().collectLatest { language ->
                // Why: a retry of the previous language would show its failure over the new language's download.
                retryJob?.cancel()
                // Why: the previous language's failure says nothing about the new one, whose text is still being read.
                uiState.update { it.copy(hasLoadFailed = false) }
                coroutineScope {
                    observeLegalDocument(
                        page = route.page,
                        language = language,
                    ).collectIndexed { index, document ->
                        showDocument(document)
                        /*
                         * Why: the download starts once the saved text was read, so one that fails at once never shows
                         * the failure over a device that holds the text.
                         */
                        if (index == 0) launch { refresh(language) }
                    }
                }
            }
        }
    }

    private fun showDocument(document: LegalDocument?) {
        uiState.update { state ->
            state.copy(
                document = document,
                // Why: an index into this very text's blocks, where the previous one may hold the section elsewhere.
                focusedBlockIndex = document?.findSectionIndex(route.anchor),
            )
        }
    }

    private suspend fun refresh(language: Language) {
        uiState.update { it.copy(hasLoadFailed = false) }
        // Why: a download that worked shows through the saved text; one that failed only matters without any.
        refreshLegalDocument(
            page = route.page,
            language = language,
        ).onFailure { uiState.update { it.copy(hasLoadFailed = true) } }
    }

    // Why: only the failure offers the retry, and a second tap while the first one loads would download it twice.
    private fun retry() {
        if (!uiState.value.showsLoadFailed || retryJob?.isActive == true) return
        trackEvent(
            name = AnalyticsEventNames.LEGAL_DOCUMENT_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.PAGE to route.page.slug),
        )
        retryJob = viewModelScope.launch { refresh(getAppLanguageFlow().first()) }
    }

    private fun openLink(link: LegalLink) {
        trackEvent(
            name = AnalyticsEventNames.LEGAL_DOCUMENT_LINK_CLICKED,
            params = mapOf(
                AnalyticsParams.PAGE to route.page.slug,
                AnalyticsParams.TARGET to link.toAnalyticsTarget(),
            ),
        )
        when (link) {
            is LegalLink.External -> emitAction(LegalDocumentUiAction.OpenUrl(link.url))

            is LegalLink.Section -> scrollTo(link.anchor)

            is LegalLink.Page -> if (link.page == route.page) {
                scrollTo(link.anchor)
            } else {
                openOtherPage(link)
            }
        }
    }

    private fun scrollTo(anchor: String?) {
        emitAction(LegalDocumentUiAction.ScrollToSection(uiState.value.document?.findSectionIndex(anchor)))
    }

    /*
     * Why: the two texts link to each other, so a link to one already open under this one goes back to it, taking its
     * place when the link asks for another section, and the two never pile up.
     */
    private fun openOtherPage(link: LegalLink.Page) {
        val target = LegalDocumentNavRoute(
            page = link.page,
            anchor = link.anchor,
        )
        appBackStack.entries.value
            .filterIsInstance<LegalDocumentNavRoute>()
            .lastOrNull { it.page == link.page }
            ?.takeIf { it != target }
            ?.let { opened ->
                navigator.navigateReplacing(
                    current = opened,
                    route = target,
                )
            }
        navigator.navigateOrPopTo(target)
    }

    private fun emitAction(action: LegalDocumentUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    private fun LegalLink.toAnalyticsTarget(): String = when (this) {
        is LegalLink.External -> EXTERNAL_TARGET
        is LegalLink.Section -> route.page.slug
        is LegalLink.Page -> page.slug
    }

    private fun LegalDocument.findSectionIndex(anchor: String?): Int? = blocks
        .indexOfFirst { block -> anchor != null && block is LegalBlock.Section && block.anchor == anchor }
        .takeIf { it >= 0 }

    private companion object {
        const val EXTERNAL_TARGET = "external"
    }
}
