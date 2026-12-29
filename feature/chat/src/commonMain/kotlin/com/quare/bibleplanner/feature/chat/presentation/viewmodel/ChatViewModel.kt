package com.quare.bibleplanner.feature.chat.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.feature.chat.domain.coordinator.ChatStreamCoordinator
import com.quare.bibleplanner.feature.chat.domain.model.ChatContextModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendRequestModel
import com.quare.bibleplanner.feature.chat.domain.model.PendingDraftModel
import com.quare.bibleplanner.feature.chat.domain.usecase.ChatUseCases
import com.quare.bibleplanner.feature.chat.presentation.GetDefaultChatSuggestions
import com.quare.bibleplanner.feature.chat.presentation.answer.ChatAnswerWait
import com.quare.bibleplanner.feature.chat.presentation.draft.ChatDraftAutosave
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatConversationGroupMapper
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatMessageUiMapper
import com.quare.bibleplanner.feature.chat.presentation.mapper.applyQuota
import com.quare.bibleplanner.feature.chat.presentation.mapper.applySend
import com.quare.bibleplanner.feature.chat.presentation.mapper.cancelRename
import com.quare.bibleplanner.feature.chat.presentation.mapper.closeDelete
import com.quare.bibleplanner.feature.chat.presentation.mapper.closeRename
import com.quare.bibleplanner.feature.chat.presentation.mapper.createEmptyChatUiState
import com.quare.bibleplanner.feature.chat.presentation.mapper.findLatestOf
import com.quare.bibleplanner.feature.chat.presentation.mapper.getThreadKeyOrNull
import com.quare.bibleplanner.feature.chat.presentation.mapper.isReadingOf
import com.quare.bibleplanner.feature.chat.presentation.mapper.startRename
import com.quare.bibleplanner.feature.chat.presentation.mapper.toReportRouteOrNull
import com.quare.bibleplanner.feature.chat.presentation.mapper.toggleActionsOf
import com.quare.bibleplanner.feature.chat.presentation.model.ChatHistoryUiState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class ChatViewModel internal constructor(
    private val useCases: ChatUseCases,
    private val draftAutosave: ChatDraftAutosave,
    private val answerWait: ChatAnswerWait,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val getDefaultSuggestions: GetDefaultChatSuggestions,
    private val coordinator: ChatStreamCoordinator,
    private val messageUiMapper: ChatMessageUiMapper,
    private val conversationGroupMapper: ChatConversationGroupMapper,
    private val navigator: Navigator,
    private val route: ChatNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<ChatUiEvent>(trackEvent) {
    val uiState: StateFlow<ChatUiState>
        field = MutableStateFlow<ChatUiState>(createEmptyChatUiState())

    val uiAction: SharedFlow<ChatUiAction>
        field = MutableSharedFlow<ChatUiAction>()

    val stateWatcher: FlowWatcher<ChatUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ChatUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val cooldownTick: Duration = 1.seconds

    private val activeConversationId: MutableStateFlow<String?> = MutableStateFlow(null)
    private var conversations: List<ChatConversationModel> = emptyList()
    private var context: ChatContextModel? = null
    private var readingContext: ChatContextModel? = null
    private var usedSuggestions: Set<String> = emptySet()
    private var isReadingThreadClaimed = false
    private var hasTypedInput = false
    private var ownsSend = false
    private var cooldownJob: Job? = null
    private var suggestionsJob: Job? = null
    private var threadMessages: List<ChatMessageModel> = emptyList()
    private var reportedContents: Set<String> = emptySet()
    private var newestMessage: Pair<String, Boolean>? = null
    private val currentThreadKey: MutableStateFlow<String> = MutableStateFlow(NEW_THREAD_KEY)
    private var isLoggedIn: Boolean = false

    init {
        loadContext()
        observeAuthentication()
        observeConversations()
        observeMessages()
        observeReportedContents()
        observeQuota()
        observeSend()
        useCases.syncRemoteChanges()
        observeDraft()
    }

    override fun onCleared() {
        super.onCleared()
        draftAutosave.flush()
    }

    override fun handleEvent(event: ChatUiEvent) {
        when (event) {
            is ChatUiEvent.OnInputChanged -> onInputChanged(event.text)

            ChatUiEvent.OnSendClick -> send(uiState.value.input)

            is ChatUiEvent.OnSuggestionClick -> onSuggestionClick(event.suggestion)

            ChatUiEvent.OnSuggestionBarToggle -> uiState.update {
                it.copy(isSuggestionBarExpanded = !it.isSuggestionBarExpanded)
            }

            ChatUiEvent.OnRetryClick -> onRetryClick()

            is ChatUiEvent.OnReportClick ->
                uiState.value
                    .toReportRouteOrNull(event.messageId)
                    ?.let(navigator::navigate)

            ChatUiEvent.OnSubscribeClick ->
                navigator.navigate(PaywallNavRoute(PaywallEntrySource.CHAT))

            ChatUiEvent.OnHistoryClick -> onHistoryClick()

            ChatUiEvent.OnHistoryDismiss -> updateHistory { it.copy(isOpen = false) }

            is ChatUiEvent.OnHistoryQueryChanged -> onHistoryQueryChanged(event.query)

            ChatUiEvent.OnNewConversationClick -> onNewConversationClick()

            is ChatUiEvent.OnConversationClick -> onConversationClick(event.conversationId)

            is ChatUiEvent.OnConversationActionsToggle -> updateHistory { it.toggleActionsOf(event.conversationId) }

            is ChatUiEvent.OnRenameConversationClick -> onRenameConversationClick(event.conversationId)

            is ChatUiEvent.OnRenameDraftChanged -> updateHistory { it.copy(renameDraft = event.title) }

            ChatUiEvent.OnRenameConfirm -> onRenameConfirm()

            ChatUiEvent.OnRenameCancel -> updateHistory(ChatHistoryUiState::cancelRename)

            is ChatUiEvent.OnDeleteConversationClick -> updateHistory {
                it.copy(deletingId = event.conversationId)
            }

            ChatUiEvent.OnDeleteConfirm -> onDeleteConfirm()

            ChatUiEvent.OnDeleteCancel -> updateHistory { it.copy(deletingId = null) }
        }
    }

    private fun refreshThreadKey() {
        currentThreadKey.value = activeConversationId.value
            ?: context?.getThreadKeyOrNull()
            ?: NEW_THREAD_KEY
    }

    private fun onInputChanged(text: String) {
        // Why: some platforms echo a restored draft back as a change, and nobody typed that.
        if (text != uiState.value.input) hasTypedInput = text.isNotEmpty()
        uiState.update { it.copy(input = text) }
        draftAutosave.schedule(
            scope = viewModelScope,
            draft = PendingDraftModel(
                threadKey = currentThreadKey.value,
                content = text,
            ),
        )
    }

    private fun observeDraft() {
        viewModelScope.launch {
            currentThreadKey
                .flatMapLatest(useCases.observeDraft::invoke)
                .collect(::onDraftChanged)
        }
    }

    private fun onDraftChanged(draft: String) {
        val input = draftAutosave.findInputToApply(
            draft = draft,
            input = uiState.value.input,
        ) ?: return
        uiState.update { it.copy(input = input) }
    }

    private fun loadContext() {
        viewModelScope.launch {
            val loaded = useCases.getContext(route)
            readingContext = loaded
            if (isReadingThreadClaimed || ownsSend) {
                switchContextTo(conversations.firstOrNull { it.id == activeConversationId.value })
                if (context == null) loadSuggestions(null)
                return@launch
            }
            context = loaded
            refreshThreadKey()
            uiState.update { it.copy(contextLabel = loaded?.label) }
            claimReadingThread()
            takeOverFirstQuestion()
            loadSuggestions(loaded)
        }
    }

    // Why: a chapter reopened before its first question is accepted has no conversation to resume it by yet.
    private fun takeOverFirstQuestion() {
        val send = coordinator.send.value ?: return
        if (send.conversationId != null || !isOfThisThread(send)) return
        // Why: owning a failed one would keep the reading's conversation from being resumed; retrying takes it over.
        ownsSend = send.isStreaming
        showSend(send)
    }

    private fun loadSuggestions(reading: ChatContextModel?) {
        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch {
            val studyQuestions = reading?.let { useCases.getSuggestions(it.passages) }.orEmpty()
            val suggestions = (studyQuestions + getDefaultSuggestions(hasReadingContext = reading != null)).distinct()
            uiState.update { state -> state.copy(suggestions = suggestions - usedSuggestions) }
        }
    }

    private fun observeAuthentication() {
        viewModelScope.launch {
            observeAuthenticatedUserId().collect { userId ->
                isLoggedIn = userId != null
                if (userId == null) return@collect
                useCases.refreshConversations()
                useCases.refreshQuota()
            }
        }
    }

    private fun observeConversations() {
        viewModelScope.launch {
            useCases.observeConversations().collect { loaded ->
                conversations = loaded
                claimReadingThread()
                refreshHistoryGroups()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeMessages() {
        viewModelScope.launch {
            activeConversationId
                .flatMapLatest { conversationId ->
                    if (conversationId == null) flowOf(emptyList()) else useCases.observeMessages(conversationId)
                }.collect(::applyMessages)
        }
    }

    private fun applyMessages(messages: List<ChatMessageModel>) {
        threadMessages = messages
        val isAwaitingAnswer = answerWait.isAwaitingAnswer(messages)
        showMessages()
        refreshThinking(isAwaitingAnswer)
        answerWait.watch(
            scope = viewModelScope,
            isAwaitingAnswer = isAwaitingAnswer,
            getMessages = { threadMessages },
            onWaitOver = { refreshThinking(isAwaitingAnswer = false) },
        )
        scrollOnNewMessage(messages)
    }

    private fun observeReportedContents() {
        viewModelScope.launch {
            useCases.observeReportedAiContent(AiContentSource.CHAT).collect { contents ->
                reportedContents = contents
                showMessages()
            }
        }
    }

    private fun showMessages() {
        val messages = messageUiMapper.map(
            messages = threadMessages,
            reportedContents = reportedContents,
        )
        uiState.update { it.copy(messages = messages) }
    }

    /*
     * Why: scrolls only when the newest (id, isStreaming) changes; scrolling on every streamed token
     * would drag the list from under someone reading further up.
     */
    private fun scrollOnNewMessage(messages: List<ChatMessageModel>) {
        val newest = messages.lastOrNull()?.let { message -> message.id to message.isStreaming }
        if (newest == null || newest == newestMessage) return
        newestMessage = newest
        emitAction(ChatUiAction.ScrollToBottom)
    }

    private fun refreshThinking(isAwaitingAnswer: Boolean) {
        val isThinking = messageUiMapper.isThinking(threadMessages) || isAwaitingAnswer
        uiState.update { it.copy(isThinking = isThinking || it.pendingQuestion != null) }
    }

    private fun observeQuota() {
        viewModelScope.launch {
            useCases.observeQuota().collect { quota -> uiState.update { it.applyQuota(quota) } }
        }
    }

    private fun observeSend() {
        viewModelScope.launch {
            coordinator.send.collectLatest(::onSendChanged)
        }
    }

    private fun onSendChanged(send: ChatSendModel?) {
        val sentTo = send?.conversationId
        // Why: a question whose conversation was deleted elsewhere goes to a new one, and the screen follows it.
        if (ownsSend && sentTo != null && sentTo != activeConversationId.value) {
            takeDraftAlong { setActiveConversation(sentTo) }
        }
        val hadPendingQuestion = uiState.value.pendingQuestion != null
        showSend(send)
        val pending = uiState.value.pendingQuestion
        // Why: the pending question shows before the server echoes it, so it needs its own scroll.
        if (pending != null && !hadPendingQuestion) emitAction(ChatUiAction.ScrollToBottom)
        if (uiState.value.failure == ChatSendFailureModel.LimitReached) {
            uiState.update { it.copy(inputMode = ChatInputMode.LOCKED) }
        }
    }

    private fun showSend(send: ChatSendModel?) {
        uiState.update { state ->
            state.applySend(
                send = send,
                isOfThisThread = send != null && isOfThisThread(send),
            )
        }
        // Why: a question refused before being accepted leaves no message behind to end the thinking.
        if (send?.isStreaming != true) refreshThinking(answerWait.isAwaitingAnswer(threadMessages))
        (uiState.value.failure as? ChatSendFailureModel.RateLimited)?.let { startCooldown(it.retryAfterSeconds) }
    }

    private inline fun takeDraftAlong(enterThread: () -> Unit) {
        val fromKey = currentThreadKey.value
        enterThread()
        draftAutosave.move(
            fromKey = fromKey,
            toKey = currentThreadKey.value,
        )
    }

    // Why: the coordinator outlives the screen, so its send may be another reading's, even one that failed long ago.
    private fun isOfThisThread(send: ChatSendModel): Boolean =
        ownsSend || currentThreadKey.value == (send.conversationId ?: send.request.context?.getThreadKeyOrNull())

    private fun onSuggestionClick(suggestion: String) {
        trackEvent(
            name = AnalyticsEventNames.AI_CHAT_SUGGESTION_CLICKED,
            params = emptyMap(),
        )
        if (!send(suggestion)) return
        usedSuggestions = usedSuggestions + suggestion
        uiState.update { state -> state.copy(suggestions = state.suggestions - suggestion) }
    }

    private fun send(message: String): Boolean {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return false
        if (!isLoggedIn) {
            navigator.navigate(LoginWarningNavRoute(LoginWarningReason.AiChat.key))
            return false
        }
        if (uiState.value.inputMode != ChatInputMode.ENABLED) return false
        if (uiState.value.isAnswering) return false
        val conversationId = activeConversationId.value
        trackEvent(
            name = AnalyticsEventNames.AI_CHAT_MESSAGE_SENT,
            params = mapOf(
                AnalyticsParams.HAS_CONTEXT to (context != null),
                AnalyticsParams.IS_NEW_CONVERSATION to (conversationId == null),
            ),
        )
        uiState.update {
            it.copy(
                input = "",
                failure = null,
                isSuggestionBarExpanded = false,
                isAnswering = true,
            )
        }
        hasTypedInput = false
        ownsSend = true
        draftAutosave.clear(currentThreadKey.value)
        coordinator.start(
            ChatSendRequestModel(
                conversationId = conversationId,
                message = trimmed,
                context = context,
            ),
        )
        return true
    }

    private fun onRetryClick() {
        uiState.update { it.copy(failure = null) }
        val threadSend = coordinator.send.value?.takeIf(::isOfThisThread)
        if (threadSend?.failure != null) {
            ownsSend = true
            coordinator.retry()
            return
        }
        threadMessages.lastOrNull { it.role == ChatRoleModel.USER }?.let { question -> send(question.content) }
    }

    private fun startCooldown(seconds: Int) {
        if (cooldownJob?.isActive == true) return
        cooldownJob = viewModelScope.launch {
            uiState.update {
                it.copy(
                    inputMode = ChatInputMode.COOLDOWN,
                    cooldownSeconds = seconds,
                )
            }
            while (uiState.value.cooldownSeconds > 0) {
                delay(cooldownTick)
                uiState.update { it.copy(cooldownSeconds = it.cooldownSeconds - 1) }
            }
            coordinator.clearFailure()
            uiState.update {
                it.copy(
                    inputMode = ChatInputMode.ENABLED,
                    failure = null,
                )
            }
        }
    }

    private fun onHistoryClick() {
        trackEvent(
            name = AnalyticsEventNames.AI_CHAT_HISTORY_OPENED,
            params = mapOf(AnalyticsParams.COUNT to conversations.size),
        )
        updateHistory { it.copy(isOpen = true) }
        viewModelScope.launch { useCases.refreshConversations() }
    }

    private fun onHistoryQueryChanged(query: String) {
        updateHistory { it.copy(query = query) }
        refreshHistoryGroups()
    }

    private fun onNewConversationClick() {
        usedSuggestions = emptySet()
        isReadingThreadClaimed = true
        hasTypedInput = false
        ownsSend = false
        context = null
        setActiveConversation(null)
        uiState.update { state ->
            state.copy(
                contextLabel = null,
                input = "",
                pendingQuestion = null,
                isThinking = false,
                failure = null,
                suggestions = emptyList(),
                isSuggestionBarExpanded = false,
                history = state.history.copy(isOpen = false),
            )
        }
        loadSuggestions(null)
    }

    private fun claimReadingThread() {
        if (isReadingThreadClaimed || ownsSend || activeConversationId.value != null) return
        val reading = context ?: return
        if (reading.planDay == null && hasTypedInput) return
        val existing = conversations.findLatestOf(reading) ?: return
        isReadingThreadClaimed = true
        takeDraftAlong { openConversation(existing.id) }
    }

    private fun onConversationClick(conversationId: String) {
        isReadingThreadClaimed = true
        openConversation(conversationId)
        updateHistory { it.copy(isOpen = false) }
    }

    private fun openConversation(conversationId: String) {
        val conversation = conversations.firstOrNull { it.id == conversationId }
        ownsSend = false
        setActiveConversation(conversationId)
        uiState.update { it.copy(contextLabel = conversation?.contextLabel) }
        showSend(coordinator.send.value)
        switchContextTo(conversation)
        viewModelScope.launch { useCases.loadMessages(conversationId) }
    }

    /*
     * Why: only this screen's own reading: another one's thread needs passages not loaded here, and
     * offering this reading's questions under it would be worse than none.
     */
    private fun switchContextTo(conversation: ChatConversationModel?) {
        val target = readingContext?.takeIf { conversation != null && it.isReadingOf(conversation) }
        if (target == context) return
        context = target
        loadSuggestions(target)
    }

    private fun onRenameConversationClick(conversationId: String) {
        updateHistory { history ->
            history.startRename(
                conversationId = conversationId,
                title = conversations.firstOrNull { it.id == conversationId }?.title.orEmpty(),
            )
        }
    }

    private fun onRenameConfirm() {
        val history = uiState.value.history
        val conversationId = history.renamingId ?: return
        val title = history.renameDraft.trim()
        updateHistory(ChatHistoryUiState::closeRename)
        if (title.isEmpty()) return
        viewModelScope.launch {
            useCases.renameConversation(
                conversationId = conversationId,
                title = title,
            )
        }
    }

    private fun onDeleteConfirm() {
        val conversationId = uiState.value.history.deletingId ?: return
        updateHistory(ChatHistoryUiState::closeDelete)
        if (activeConversationId.value == conversationId) onNewConversationClick()
        viewModelScope.launch {
            useCases.deleteConversation(conversationId).onFailure { throwable ->
                Logger.e(throwable) { "Failed to delete the conversation" }
                useCases.refreshConversations()
            }
        }
    }

    private fun refreshHistoryGroups() {
        updateHistory { history ->
            history.copy(
                groups = conversationGroupMapper.map(
                    conversations = conversations,
                    activeConversationId = activeConversationId.value,
                    query = history.query,
                ),
                hasConversations = conversations.isNotEmpty(),
            )
        }
    }

    private fun setActiveConversation(conversationId: String?) {
        activeConversationId.value = conversationId
        uiState.update { it.copy(activeConversationId = conversationId) }
        refreshThreadKey()
        refreshHistoryGroups()
    }

    private fun updateHistory(transform: (ChatHistoryUiState) -> ChatHistoryUiState) {
        uiState.update { state -> state.copy(history = transform(state.history)) }
    }

    private fun emitAction(action: ChatUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    private companion object {
        const val NEW_THREAD_KEY = "new"
    }
}
