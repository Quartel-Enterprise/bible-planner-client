package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.core.date.RelativeTime
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationBucket
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationGroupUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatConversationUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatHistoryUiState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuotaUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuoteUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeKind
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ChatMapperTest {
    private val mapper = ChatMapper()
    private val date = LocalDate.parse("2025-11-05")

    @Test
    fun `GIVEN a chat that just opened WHEN mapping the state THEN everything is empty`() {
        // Given
        val state = uiState()

        // When
        val chat = mapper.mapState(state)

        // Then
        assertEquals(
            ChatState(
                conversationId = null,
                contextLabel = null,
                messages = emptyList(),
                pendingQuestion = null,
                suggestions = emptyList(),
                input = "",
                inputMode = ChatInputMode.ENABLED,
                cooldownSeconds = 0,
                remainingFree = null,
                isThinking = false,
                isAnswering = false,
                failure = null,
                query = "",
                hasConversations = false,
                conversationGroups = emptyList(),
                failureCause = null,
            ),
            chat,
        )
    }

    @Test
    fun `GIVEN a conversation WHEN mapping the state THEN keeps its reading and what surrounds the thread`() {
        // Given
        val state = uiState().copy(
            activeConversationId = "c1",
            contextLabel = "Genesis 1-3",
            suggestions = listOf("A suggestion", "Another suggestion"),
            input = "A draft",
            inputMode = ChatInputMode.COOLDOWN,
            cooldownSeconds = 12,
        )

        // When
        val chat = mapper.mapState(state)

        // Then
        assertEquals("c1", chat.conversationId)
        assertEquals("Genesis 1-3", chat.contextLabel)
        assertEquals(listOf("A suggestion", "Another suggestion"), chat.suggestions)
        assertEquals("A draft", chat.input)
        assertEquals(ChatInputMode.COOLDOWN, chat.inputMode)
        assertEquals(12, chat.cooldownSeconds)
    }

    @Test
    fun `GIVEN a thread WHEN mapping the state THEN keeps its messages in order with their quotes`() {
        // Given
        val state = uiState().copy(
            messages = listOf(
                message(),
                ChatMessageUiModel(
                    id = "m2",
                    text = "It says In the beginning",
                    quotes = listOf(
                        ChatQuoteUiModel(
                            start = 0,
                            end = 2,
                        ),
                        ChatQuoteUiModel(
                            start = 8,
                            end = 24,
                        ),
                    ),
                    isFromUser = false,
                    isStreaming = true,
                    isFailed = false,
                    isReported = false,
                ),
                message().copy(
                    id = "m3",
                    isFromUser = false,
                    isFailed = true,
                    isReported = false,
                ),
            ),
        )

        // When
        val messages = mapper.mapState(state).messages

        // Then
        assertEquals(
            listOf(
                ChatMessageState(
                    id = "m1",
                    text = QUESTION,
                    quotes = emptyList(),
                    isFromUser = true,
                    isStreaming = false,
                    isFailed = false,
                ),
                ChatMessageState(
                    id = "m2",
                    text = "It says In the beginning",
                    quotes = listOf(
                        ChatQuoteState(
                            start = 0,
                            end = 2,
                        ),
                        ChatQuoteState(
                            start = 8,
                            end = 24,
                        ),
                    ),
                    isFromUser = false,
                    isStreaming = true,
                    isFailed = false,
                ),
                ChatMessageState(
                    id = "m3",
                    text = QUESTION,
                    quotes = emptyList(),
                    isFromUser = false,
                    isStreaming = false,
                    isFailed = true,
                ),
            ),
            messages,
        )
    }

    @Test
    fun `GIVEN a question the thread does not have yet WHEN mapping the state THEN it is pending`() {
        // Given
        val state = uiState().copy(
            messages = listOf(message().copy(text = "An older question")),
            pendingQuestion = QUESTION,
        )

        // When
        val pendingQuestion = mapper.mapState(state).pendingQuestion

        // Then
        assertEquals(QUESTION, pendingQuestion)
    }

    @Test
    fun `GIVEN a question the thread already has WHEN mapping the state THEN it is not pending`() {
        // Given
        val state = uiState().copy(
            messages = listOf(message()),
            pendingQuestion = QUESTION,
        )

        // When
        val pendingQuestion = mapper.mapState(state).pendingQuestion

        // Then
        assertNull(pendingQuestion)
    }

    @Test
    fun `GIVEN free questions left and none left WHEN mapping the state THEN says how many`() {
        // Given
        val states = listOf(3, 0).map { remainingFree ->
            uiState().copy(quota = ChatQuotaUiModel(remainingFree = remainingFree))
        }

        // When
        val counts = states.map { state -> mapper.mapState(state).remainingFree }

        // Then
        assertEquals(listOf<Int?>(3, 0), counts)
    }

    @Test
    fun `GIVEN an answer awaited and one being written WHEN mapping the state THEN each says its own`() {
        // Given
        val states = listOf(
            uiState().copy(isThinking = true),
            uiState().copy(isAnswering = true),
        )

        // When
        val (thinking, answering) = states.map(mapper::mapState)

        // Then
        assertEquals(true, thinking.isThinking)
        assertEquals(false, thinking.isAnswering)
        assertEquals(false, answering.isThinking)
        assertEquals(true, answering.isAnswering)
    }

    @Test
    fun `GIVEN each failure WHEN mapping the state THEN only the free limit has none`() {
        // Given
        val states = listOf(
            ChatSendFailureModel.RateLimited(retryAfterSeconds = 12),
            ChatSendFailureModel.Generic,
            ChatSendFailureModel.ConversationGone,
            ChatSendFailureModel.LimitReached,
        ).map { failure -> uiState().copy(failure = failure) }

        // When
        val failures = states.map { state -> mapper.mapState(state).failure }

        // Then
        assertEquals(
            listOf(
                ChatFailure.RateLimited,
                ChatFailure.Generic,
                ChatFailure.Generic,
                null,
            ),
            failures,
        )
    }

    @Test
    fun `GIVEN the free limit reached WHEN mapping the state THEN the input is locked`() {
        // Given
        val state = uiState().copy(
            inputMode = ChatInputMode.LOCKED,
            failure = ChatSendFailureModel.LimitReached,
        )

        // When
        val chat = mapper.mapState(state)

        // Then
        assertEquals(ChatInputMode.LOCKED, chat.inputMode)
        assertNull(chat.failure)
    }

    @Test
    fun `GIVEN a search without results WHEN mapping the state THEN still says there are conversations`() {
        // Given
        val state = uiState(
            query = "gen",
            hasConversations = true,
        )

        // When
        val chat = mapper.mapState(state)

        // Then
        assertEquals("gen", chat.query)
        assertEquals(true, chat.hasConversations)
        assertEquals(emptyList(), chat.conversationGroups)
    }

    @Test
    fun `GIVEN every group of the history WHEN mapping the state THEN only the months have a month and a year`() {
        // Given
        val state = uiState(
            groups = listOf(
                ChatConversationBucket.Today,
                ChatConversationBucket.Yesterday,
                ChatConversationBucket.LastSevenDays,
                ChatConversationBucket.InMonth(
                    month = Month.DECEMBER,
                    year = 2025,
                ),
                ChatConversationBucket.InMonth(
                    month = Month.JANUARY,
                    year = 2025,
                ),
            ).map { bucket ->
                ChatConversationGroupUiModel(
                    bucket = bucket,
                    conversations = emptyList(),
                )
            },
        )

        // When
        val groups = mapper.mapState(state).conversationGroups

        // Then
        assertEquals(
            listOf(
                emptyGroup(ConversationGroupKind.Today),
                emptyGroup(ConversationGroupKind.Yesterday),
                emptyGroup(ConversationGroupKind.LastSevenDays),
                emptyGroup(
                    kind = ConversationGroupKind.Month,
                    month = 12,
                    year = 2025,
                ),
                emptyGroup(
                    kind = ConversationGroupKind.Month,
                    month = 1,
                    year = 2025,
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN the conversations of a group WHEN mapping the state THEN each says how long ago it was active`() {
        // Given
        val state = uiState(
            groups = listOf(
                ChatConversationGroupUiModel(
                    bucket = ChatConversationBucket.Today,
                    conversations = listOf(
                        ChatConversationUiModel(
                            id = "c1",
                            title = "A title",
                            preview = "A preview",
                            relativeTime = RelativeTime.HoursAgo(2),
                            isActive = true,
                        ),
                        ChatConversationUiModel(
                            id = "c2",
                            title = "Another title",
                            preview = null,
                            relativeTime = RelativeTime.OlderThanADay(DateRepresentation.Custom(date)),
                            isActive = false,
                        ),
                    ),
                ),
            ),
        )

        // When
        val conversations = mapper
            .mapState(state)
            .conversationGroups
            .single()
            .conversations

        // Then
        assertEquals(
            listOf(
                ConversationState(
                    id = "c1",
                    title = "A title",
                    preview = "A preview",
                    lastActive = RelativeTimeState(
                        kind = RelativeTimeKind.HoursAgo,
                        count = 2,
                        date = null,
                    ),
                    isActive = true,
                ),
                ConversationState(
                    id = "c2",
                    title = "Another title",
                    preview = null,
                    lastActive = RelativeTimeState(
                        kind = RelativeTimeKind.OnDate,
                        count = null,
                        date = date,
                    ),
                    isActive = false,
                ),
            ),
            conversations,
        )
    }

    @Test
    fun `GIVEN the events of a single step WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            ChatEvent.ChangeInput(text = "A draft"),
            ChatEvent.AskSuggestion(text = "A suggestion"),
            ChatEvent.Retry,
            ChatEvent.Subscribe,
            ChatEvent.Search(query = "gen"),
            ChatEvent.StartConversation,
            ChatEvent.OpenConversation(id = "c1"),
        )

        // When
        val uiEvents = events.map { event ->
            mapper.mapEvent(
                event = event,
                state = uiState(),
            )
        }

        // Then
        assertEquals(
            listOf(
                ChatUiEvent.OnInputChanged("A draft"),
                ChatUiEvent.OnSuggestionClick("A suggestion"),
                ChatUiEvent.OnRetryClick,
                ChatUiEvent.OnSubscribeClick,
                ChatUiEvent.OnHistoryQueryChanged("gen"),
                ChatUiEvent.OnNewConversationClick,
                ChatUiEvent.OnConversationClick("c1"),
            ).map { event -> listOf(event) },
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a question the chat would not take WHEN sending it THEN leaves the draft alone`() {
        // Given
        val event = ChatEvent.Send(text = QUESTION)
        val states = listOf(
            uiState().copy(isAnswering = true),
            uiState().copy(inputMode = ChatInputMode.COOLDOWN),
            uiState().copy(inputMode = ChatInputMode.LOCKED),
        )

        // When
        val uiEvents = states.flatMap { state ->
            mapper.mapEvent(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), uiEvents)
    }

    @Test
    fun `GIVEN a question WHEN sending it THEN sets the input and then sends it`() {
        // Given
        val event = ChatEvent.Send(text = QUESTION)

        // When
        val uiEvents = mapper.mapEvent(
            event = event,
            state = uiState(),
        )

        // Then
        assertEquals(
            listOf(
                ChatUiEvent.OnInputChanged(QUESTION),
                ChatUiEvent.OnSendClick,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN the list of conversations WHEN opening it THEN tells it opened and leaves the drawer closed`() {
        // Given
        val event = ChatEvent.OpenHistory

        // When
        val uiEvents = mapper.mapEvent(
            event = event,
            state = uiState(),
        )

        // Then
        assertEquals(
            listOf<ChatUiEvent>(
                ChatUiEvent.OnHistoryClick,
                ChatUiEvent.OnHistoryDismiss,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a new title WHEN renaming a conversation THEN clicks and drafts and confirms`() {
        // Given
        val event = ChatEvent.RenameConversation(
            id = "c1",
            title = "A title",
        )

        // When
        val uiEvents = mapper.mapEvent(
            event = event,
            state = uiState(),
        )

        // Then
        assertEquals(
            listOf(
                ChatUiEvent.OnRenameConversationClick("c1"),
                ChatUiEvent.OnRenameDraftChanged("A title"),
                ChatUiEvent.OnRenameConfirm,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a conversation WHEN deleting it THEN clicks and confirms`() {
        // Given
        val event = ChatEvent.DeleteConversation(id = "c1")

        // When
        val uiEvents = mapper.mapEvent(
            event = event,
            state = uiState(),
        )

        // Then
        assertEquals(
            listOf(
                ChatUiEvent.OnDeleteConversationClick("c1"),
                ChatUiEvent.OnDeleteConfirm,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN an open chat WHEN going back THEN there is no event`() {
        // Given
        val event = ChatEvent.Back

        // When
        val uiEvents = mapper.mapEvent(
            event = event,
            state = uiState(),
        )

        // Then
        assertEquals(emptyList(), uiEvents)
    }

    @Test
    fun `GIVEN the scroll to the bottom WHEN mapping the action THEN scrolls to the end`() {
        // Given
        val uiAction = ChatUiAction.ScrollToBottom

        // When
        val action = mapper.mapAction(uiAction)

        // Then
        assertEquals<ChatAction>(ChatAction.ScrollToEnd, action)
    }

    @Test
    fun `GIVEN a question the connection failed WHEN mapping the state THEN names each cause`() {
        // Given
        val states = ConnectionFailureCause.entries.map { cause ->
            uiState().copy(failure = ChatSendFailureModel.Connection(cause))
        }

        // When
        val causes = states.map { state -> mapper.mapState(state).failureCause }

        // Then
        assertEquals(
            listOf<ConnectionCause?>(
                ConnectionCause.Server,
                ConnectionCause.Offline,
                ConnectionCause.Unconfirmed,
                ConnectionCause.SlowNetwork,
                ConnectionCause.CaptivePortal,
                ConnectionCause.WrongClock,
            ),
            causes,
        )
    }

    @Test
    fun `GIVEN a failure that is not of the connection WHEN mapping the state THEN there is no cause`() {
        // Given
        val states = listOf(
            ChatSendFailureModel.RateLimited(retryAfterSeconds = 12),
            ChatSendFailureModel.Generic,
            ChatSendFailureModel.ConversationGone,
            ChatSendFailureModel.LimitReached,
        ).map { failure -> uiState().copy(failure = failure) }

        // When
        val causes = states.map { state -> mapper.mapState(state).failureCause }

        // Then
        assertEquals(List<ConnectionCause?>(states.size) { null }, causes)
    }

    private fun message(): ChatMessageUiModel = ChatMessageUiModel(
        id = "m1",
        text = QUESTION,
        quotes = emptyList(),
        isFromUser = true,
        isStreaming = false,
        isFailed = false,
        isReported = false,
    )

    private fun emptyGroup(
        kind: ConversationGroupKind,
        month: Int? = null,
        year: Int? = null,
    ): ConversationGroupState = ConversationGroupState(
        kind = kind,
        month = month,
        year = year,
        conversations = emptyList(),
    )

    private fun uiState(
        query: String = "",
        groups: List<ChatConversationGroupUiModel> = emptyList(),
        hasConversations: Boolean = false,
    ): ChatUiState = ChatUiState(
        activeConversationId = null,
        contextLabel = null,
        messages = emptyList(),
        pendingQuestion = null,
        suggestions = emptyList(),
        isSuggestionBarExpanded = false,
        input = "",
        inputMode = ChatInputMode.ENABLED,
        cooldownSeconds = 0,
        quota = null,
        isThinking = false,
        isAnswering = false,
        failure = null,
        history = ChatHistoryUiState(
            isOpen = false,
            query = query,
            groups = groups,
            hasConversations = hasConversations,
            expandedActionsId = null,
            renamingId = null,
            renameDraft = "",
            deletingId = null,
        ),
    )

    private companion object {
        const val QUESTION = "A question"
    }
}
