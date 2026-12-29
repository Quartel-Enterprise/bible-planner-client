package com.quare.bibleplanner.feature.chat.presentation.viewmodel

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.ChatEntrySource
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.chat.domain.coordinator.FakeChatStreamCoordinator
import com.quare.bibleplanner.feature.chat.domain.coordinator.FakeChatSyncCoordinator
import com.quare.bibleplanner.feature.chat.domain.model.ChatContextModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuotaModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendRequestModel
import com.quare.bibleplanner.feature.chat.domain.repository.FakeChatRepository
import com.quare.bibleplanner.feature.chat.domain.usecase.ChatUseCases
import com.quare.bibleplanner.feature.chat.domain.usecase.DeleteChatConversationUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.LoadChatMessagesUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatConversationsUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatDraftUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatMessagesUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.ObserveChatQuotaUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RefreshChatConversationsUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RefreshChatQuotaUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.RenameChatConversationUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.SaveChatDraftUseCase
import com.quare.bibleplanner.feature.chat.domain.usecase.SyncChatRemoteChangesUseCase
import com.quare.bibleplanner.feature.chat.presentation.answer.ChatAnswerWait
import com.quare.bibleplanner.feature.chat.presentation.draft.ChatDraftAutosave
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatConversationGroupMapper
import com.quare.bibleplanner.feature.chat.presentation.mapper.ChatMessageUiMapper
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiAction
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiEvent
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class ChatViewModelTest {
    private val readingPlanDay = ChatPlanDayModel(
        dayNumber = 4,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val genesis40 = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 40,
    )
    private val genesis41 = genesis40.copy(chapterNumber = 41)
    private val exodus40 = genesis40.copy(bookId = BookId.EXO)
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val repository = FakeChatRepository()
    private val coordinator = FakeChatStreamCoordinator()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val navigator = Navigator()
    private val authenticatedUserId = MutableStateFlow<String?>("user-1")
    private val reportedContents: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())
    private var chatContext: ChatContextModel? = null
    private var contextGate: CompletableDeferred<Unit>? = null
    private var chatSuggestions: List<String> = emptyList()
    private var defaultSuggestions: List<String> = emptyList()
    private var entrySource: ChatEntrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
    private var chapterBookId: String? = null
    private var chapterNumber: Int? = null
    private val requestedContextRoutes = mutableListOf<ChatNavRoute>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN typed text WHEN sending THEN the request reaches the coordinator and the input clears`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals("Por que Caim matou Abel?", coordinator.startedRequests.single().message)
            assertNull(coordinator.startedRequests.single().conversationId)
            assertEquals("", viewModel.uiState.value.input)
            assertTrue(trackedEvents.any { it.first == AnalyticsEventNames.AI_CHAT_MESSAGE_SENT })
        }

    @Test
    fun `GIVEN a signed-out reader WHEN sending THEN login is asked`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        val viewModel = createViewModel()
        val commands = mutableListOf<NavigationCommand>()
        val collection = launch { navigator.commands.collect(commands::add) }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.AiChat.key)),
            ),
            commands,
        )
        assertTrue(trackedEvents.none { it.first == AnalyticsEventNames.AI_CHAT_MESSAGE_SENT })
        collection.cancel()
    }

    @Test
    fun `GIVEN a signed-out reader WHEN they sign in THEN the history and quota load`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        createViewModel()
        assertTrue(repository.refreshedConversations == 0)

        // When
        authenticatedUserId.value = "user-1"

        // Then
        assertTrue(repository.refreshedConversations > 0)
        assertTrue(repository.refreshedQuota > 0)
    }

    @Test
    fun `GIVEN the study has no questions WHEN opening the chat THEN the starters stand in`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = emptyList()
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN study questions WHEN opening the chat from the study THEN its questions lead the starters`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN a study question repeats a starter WHEN opening the chat THEN it is offered once`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(SUGGESTION, STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN the study is generated WHEN opening from the day THEN its questions lead the starters`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_FAB
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(SUGGESTION, STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN no study is generated WHEN opening from the day THEN the starters stand alone`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.DAY_FAB
            chatContext = readingContext()
            chatSuggestions = emptyList()
            defaultSuggestions = listOf(STARTER)

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        }

    @Test
    fun `GIVEN the day already has a conversation WHEN opening the chat THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(listOf("day-conversation"), repository.loadedConversationIds)
            assertEquals("Gênesis 4-7", viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN the chapter already has a conversation WHEN opening the chat from its study THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.CHAPTER_STUDY
            chatContext = chapterContext(genesis40)
            repository.conversations.value = listOf(
                chapterConversation(
                    id = "genesis-40",
                    chapter = genesis40,
                ),
            )

            // When
            val viewModel = createViewModel()

            // Then
            assertEquals(
                expected = "genesis-40",
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertEquals(
                expected = listOf("genesis-40"),
                actual = repository.loadedConversationIds,
            )
        }

    @Test
    fun `GIVEN a conversation of another day WHEN opening the chat THEN a new one is started`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay.copy(dayNumber = 5)))

            // When
            createViewModel()

            // Then
            assertTrue(repository.loadedConversationIds.isEmpty())
        }

    @Test
    fun `GIVEN the day has a conversation WHEN starting a new one THEN it is left behind`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        defaultSuggestions = listOf(STARTER)
        repository.conversations.value = listOf(conversation(planDay = readingPlanDay))
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

        // Then
        assertNull(viewModel.uiState.value.contextLabel)
        assertEquals(listOf(STARTER), viewModel.uiState.value.suggestions)
        assertNull(viewModel.uiState.value.activeConversationId)
    }

    @Test
    fun `GIVEN a new conversation was started WHEN the day thread syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

            // Then
            assertTrue(repository.loadedConversationIds.isEmpty())
            assertNull(viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN a question with no answer yet WHEN watching from another device THEN it thinks`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(
                "day-conversation" to listOf(
                    ChatMessageModel(
                        id = "question-1",
                        role = ChatRoleModel.USER,
                        content = SUGGESTION,
                        quotes = emptyList(),
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                ),
            )
            val viewModel = createViewModel()

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertTrue(viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN an answered question WHEN watching from another device THEN it does not think`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(
                "day-conversation" to listOf(
                    ChatMessageModel(
                        id = "question-1",
                        role = ChatRoleModel.USER,
                        content = SUGGESTION,
                        quotes = emptyList(),
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                    ChatMessageModel(
                        id = "answer-1",
                        role = ChatRoleModel.ASSISTANT,
                        content = "Por inveja.",
                        quotes = emptyList(),
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Clock.System.now(),
                    ),
                ),
            )
            val viewModel = createViewModel()

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertTrue(!viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a saved draft WHEN opening the chat THEN the composer is filled`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "Por que")

        // When
        val viewModel = createViewModel()

        // Then
        assertEquals("Por que", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN typing in the day thread WHEN switching threads before the save THEN it lands in the day slot`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

            // When
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)
            advanceUntilIdle()

            // Then
            assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
            assertNull(repository.drafts.value["new"])
        }

    @Test
    fun `GIVEN a hydrated composer WHEN the draft is cleared elsewhere THEN the composer clears`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "teste")
            val viewModel = createViewModel()
            assertEquals("teste", viewModel.uiState.value.input)

            // When
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "")

            // Then
            assertEquals("", viewModel.uiState.value.input)
        }

    @Test
    fun `GIVEN local typing WHEN the draft is cleared elsewhere THEN the typing is kept`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "teste")
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("minha pergunta"))

        // When
        repository.drafts.value = mapOf(DAY_DRAFT_KEY to "")

        // Then
        assertEquals("minha pergunta", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN typed text WHEN the debounce elapses THEN the draft is saved`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

        // When
        advanceUntilIdle()

        // Then
        assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN text typed within the debounce WHEN the chat closes THEN the draft is saved`() = viewModelStore.runTest {
        // Given
        chatContext = readingContext()
        val viewModel = viewModelStore.create(ChatViewModel::class) { createViewModel() }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim"))

        // When
        viewModelStore.clear()

        // Then
        assertEquals("Por que Caim", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN a saved draft just sent WHEN the chat closes during the clearing write THEN the draft is cleared`() =
        viewModelStore.runTest {
            // Given
            chatContext = readingContext()
            repository.drafts.value = mapOf(DAY_DRAFT_KEY to "Por que Caim")
            repository.draftWriteDelay = 1.seconds
            val viewModel = viewModelStore.create(ChatViewModel::class) { createViewModel() }
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            viewModelStore.clear()
            advanceUntilIdle()

            // Then
            assertEquals("", repository.drafts.value[DAY_DRAFT_KEY])
        }

    @Test
    fun `GIVEN a draft WHEN the question is sent THEN the draft is cleared`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        advanceUntilIdle()

        // Then
        assertEquals("", repository.drafts.value[DAY_DRAFT_KEY])
    }

    @Test
    fun `GIVEN the suggestion bar is open WHEN sending THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnSuggestionBarToggle)
        assertTrue(viewModel.uiState.value.isSuggestionBarExpanded)
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(!viewModel.uiState.value.isSuggestionBarExpanded)
    }

    @Test
    fun `GIVEN the suggestion bar is open WHEN tapping a chip THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModelWithSuggestion()
        viewModel.onEvent(ChatUiEvent.OnSuggestionBarToggle)

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertTrue(!viewModel.uiState.value.isSuggestionBarExpanded)
        assertEquals(SUGGESTION, coordinator.startedRequests.single().message)
    }

    @Test
    fun `GIVEN a new conversation WHEN sending THEN the suggestions leave before the answer`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModelWithSuggestion()
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showInitialSuggestions)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Abel foi morto?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            val state = viewModel.uiState.value
            assertTrue(state.messages.isEmpty())
            assertTrue(!state.showInitialSuggestions)
        }

    @Test
    fun `GIVEN a typed question WHEN sending it THEN the thread is scrolled to the bottom`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        val actions = mutableListOf<ChatUiAction>()
        val collection = launch { viewModel.uiAction.collect(actions::add) }
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(actions.contains(ChatUiAction.ScrollToBottom))
        collection.cancel()
    }

    @Test
    fun `GIVEN a native UI watches the state WHEN typing THEN receives the typed input`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        val states = mutableListOf<ChatUiState>()
        viewModel.stateWatcher.observe { states += it }

        // When
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // Then
        assertEquals(
            expected = "Por que Caim matou Abel?",
            actual = states.last().input,
        )
        assertEquals(
            expected = viewModel.uiState.value,
            actual = states.last(),
        )
    }

    @Test
    fun `GIVEN a native UI watches the actions WHEN sending a question THEN receives the scroll to the bottom`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            val watchedActions = mutableListOf<ChatUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertTrue(watchedActions.contains(ChatUiAction.ScrollToBottom))
        }

    @Test
    fun `GIVEN an open thread WHEN a streamed answer appears and its tokens arrive THEN it scrolls once`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(CONVERSATION_ID to listOf(question()))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))
            val actions = mutableListOf<ChatUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }

            // When
            streamAnswer(
                listOf(
                    "Caim",
                    "Caim matou",
                    "Caim matou Abel",
                    "Caim matou Abel por inveja.",
                ),
            )

            // Then
            assertEquals(
                expected = listOf<ChatUiAction>(ChatUiAction.ScrollToBottom),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a streamed answer WHEN it finishes THEN it scrolls once more and never per token`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(conversation(planDay = null))
            repository.messages.value = mapOf(CONVERSATION_ID to listOf(question()))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))
            val actions = mutableListOf<ChatUiAction>()
            backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
            streamAnswer(
                listOf(
                    "Caim",
                    "Caim matou",
                    "Caim matou Abel por inveja.",
                ),
            )

            // When
            repository.messages.value = mapOf(
                CONVERSATION_ID to listOf(
                    question(),
                    answer(
                        content = "Caim matou Abel por inveja.",
                        isStreaming = false,
                    ),
                ),
            )

            // Then
            assertEquals(
                expected = listOf<ChatUiAction>(
                    ChatUiAction.ScrollToBottom,
                    ChatUiAction.ScrollToBottom,
                ),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN a signed-out reader WHEN tapping a suggestion THEN the chip is kept`() = runTest(testDispatcher) {
        // Given
        authenticatedUserId.value = null
        val viewModel = createViewModelWithSuggestion()

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
        assertEquals(listOf(SUGGESTION), viewModel.uiState.value.suggestions)
    }

    @Test
    fun `GIVEN a signed-in reader WHEN tapping a suggestion THEN it is sent and spent`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModelWithSuggestion()

        // When
        viewModel.onEvent(ChatUiEvent.OnSuggestionClick(SUGGESTION))

        // Then
        assertEquals(SUGGESTION, coordinator.startedRequests.single().message)
        assertTrue(
            viewModel.uiState.value.suggestions
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN blank text WHEN sending THEN nothing is sent`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("   "))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertTrue(coordinator.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a conversation accepted by the server WHEN it streams THEN its messages are shown`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            repository.messages.value = mapOf(
                "conversation-1" to listOf(
                    ChatMessageModel(
                        id = "message-1",
                        role = ChatRoleModel.ASSISTANT,
                        content = "Caim matou Abel por inveja.",
                        quotes = emptyList(),
                        isStreaming = false,
                        isFailed = false,
                        createdAt = Instant.parse("2026-08-06T15:00:00Z"),
                    ),
                ),
            )
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que?"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.accept("conversation-1")

            // Then
            assertEquals(
                listOf("message-1"),
                viewModel.uiState.value.messages
                    .map { it.id },
            )
            assertEquals("conversation-1", viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN an exhausted quota WHEN it arrives THEN the input locks and sending is refused`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()

            // When
            repository.quota.value = ChatQuotaModel(
                usedCount = 10,
                freeLimit = 10,
                isPro = false,
            )
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Mais uma pergunta"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(ChatInputMode.LOCKED, viewModel.uiState.value.inputMode)
            assertTrue(coordinator.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a free user with questions left WHEN quota arrives THEN the remaining count is shown`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()

            // When
            repository.quota.value = ChatQuotaModel(
                usedCount = 7,
                freeLimit = 10,
                isPro = false,
            )

            // Then
            assertEquals(
                3,
                viewModel.uiState.value.quota
                    ?.remainingFree,
            )
            assertEquals(ChatInputMode.ENABLED, viewModel.uiState.value.inputMode)
        }

    @Test
    fun `GIVEN a pro user WHEN quota arrives THEN no quota footer is shown`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        repository.quota.value = ChatQuotaModel(
            usedCount = 42,
            freeLimit = 10,
            isPro = true,
        )

        // Then
        assertNull(viewModel.uiState.value.quota)
        assertEquals(ChatInputMode.ENABLED, viewModel.uiState.value.inputMode)
    }

    @Test
    fun `GIVEN an answer streaming WHEN sending again THEN the text is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Primeira"))
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Segunda"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertEquals(1, coordinator.startedRequests.size)
        assertEquals("Segunda", viewModel.uiState.value.input)
    }

    @Test
    fun `GIVEN a question just sent WHEN not echoed back yet THEN it shows locally`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que Caim matou Abel?"))

        // When
        viewModel.onEvent(ChatUiEvent.OnSendClick)

        // Then
        assertEquals("Por que Caim matou Abel?", viewModel.uiState.value.visiblePendingQuestion)
        assertTrue(viewModel.uiState.value.isThinking)
    }

    @Test
    fun `GIVEN a rate-limited answer WHEN it fails THEN the input enters the cooldown state`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Pergunta"))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.fail(ChatSendFailureModel.RateLimited(retryAfterSeconds = 12))

            // Then
            assertEquals(ChatInputMode.COOLDOWN, viewModel.uiState.value.inputMode)
            assertEquals(12, viewModel.uiState.value.cooldownSeconds)
        }

    @Test
    fun `GIVEN the subscribe action WHEN clicked THEN the paywall click is tracked`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnSubscribeClick)

        // Then
        assertTrue(trackedEvents.any { it.first == AnalyticsEventNames.AI_CHAT_SUBSCRIBE_CLICKED })
    }

    @Test
    fun `GIVEN a conversation being renamed WHEN confirmed THEN the new title is persisted`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
            viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("  Caim e Abel  "))

            // When
            viewModel.onEvent(ChatUiEvent.OnRenameConfirm)

            // Then
            assertEquals(listOf("conversation-1" to "Caim e Abel"), repository.renamed)
            assertNull(viewModel.uiState.value.history.renamingId)
        }

    @Test
    fun `GIVEN a blank rename WHEN confirmed THEN the old title is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
        viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("   "))

        // When
        viewModel.onEvent(ChatUiEvent.OnRenameConfirm)

        // Then
        assertTrue(repository.renamed.isEmpty())
    }

    @Test
    fun `GIVEN a conversation marked for deletion WHEN confirmed THEN it is deleted`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnDeleteConfirm)

        // Then
        assertEquals(listOf("conversation-1"), repository.deleted)
        assertNull(viewModel.uiState.value.history.deletingId)
    }

    @Test
    fun `GIVEN a conversation picked from the history WHEN clicked THEN its messages load and the drawer closes`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnHistoryClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("conversation-1"))

            // Then
            assertEquals(listOf("conversation-1"), repository.loadedConversationIds)
            assertEquals(false, viewModel.uiState.value.history.isOpen)
            assertEquals("conversation-1", viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN a conversation row WHEN toggling its actions twice THEN they open and close`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnConversationActionsToggle("conversation-1"))
            val expandedId = viewModel.uiState.value.history.expandedActionsId

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationActionsToggle("conversation-1"))

            // Then
            assertEquals(
                expected = "conversation-1",
                actual = expandedId,
            )
            assertNull(viewModel.uiState.value.history.expandedActionsId)
        }

    @Test
    fun `GIVEN a conversation being renamed WHEN cancelled THEN the rename is dropped`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnRenameConversationClick("conversation-1"))
        viewModel.onEvent(ChatUiEvent.OnRenameDraftChanged("Caim"))

        // When
        viewModel.onEvent(ChatUiEvent.OnRenameCancel)

        // Then
        assertNull(viewModel.uiState.value.history.renamingId)
        assertEquals(
            expected = "",
            actual = viewModel.uiState.value.history.renameDraft,
        )
        assertTrue(repository.renamed.isEmpty())
    }

    @Test
    fun `GIVEN a conversation marked for deletion WHEN cancelled THEN it is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnDeleteCancel)

        // Then
        assertNull(viewModel.uiState.value.history.deletingId)
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun `GIVEN a deletion the server refuses WHEN confirmed THEN the history is pulled again`() =
        runTest(testDispatcher) {
            // Given
            repository.deleteFailure = RuntimeException("offline")
            val viewModel = createViewModel()
            val refreshesBefore = repository.refreshedConversations
            viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick("conversation-1"))

            // When
            viewModel.onEvent(ChatUiEvent.OnDeleteConfirm)

            // Then
            assertEquals(
                expected = refreshesBefore + 1,
                actual = repository.refreshedConversations,
            )
        }

    @Test
    fun `GIVEN the history WHEN typing a search THEN the query is kept`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()

        // When
        viewModel.onEvent(ChatUiEvent.OnHistoryQueryChanged("caim"))

        // Then
        assertEquals(
            expected = "caim",
            actual = viewModel.uiState.value.history.query,
        )
    }

    @Test
    fun `GIVEN the open history WHEN dismissed THEN it closes`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnHistoryClick)

        // When
        viewModel.onEvent(ChatUiEvent.OnHistoryDismiss)

        // Then
        assertEquals(
            expected = false,
            actual = viewModel.uiState.value.history.isOpen,
        )
    }

    @Test
    fun `GIVEN a failed answer WHEN retrying THEN the coordinator retries it`() = runTest(testDispatcher) {
        // Given
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Pergunta"))
        viewModel.onEvent(ChatUiEvent.OnSendClick)
        coordinator.fail(ChatSendFailureModel.Generic)

        // When
        viewModel.onEvent(ChatUiEvent.OnRetryClick)

        // Then
        assertEquals(
            expected = 1,
            actual = coordinator.retryCount,
        )
        assertNull(viewModel.uiState.value.failure)
    }

    @Test
    fun `GIVEN an unanswered question in the thread WHEN retrying THEN it is asked again`() = runTest(testDispatcher) {
        // Given
        repository.messages.value = mapOf(
            "conversation-1" to listOf(
                ChatMessageModel(
                    id = "question-1",
                    role = ChatRoleModel.USER,
                    content = SUGGESTION,
                    quotes = emptyList(),
                    isStreaming = false,
                    isFailed = true,
                    createdAt = Instant.parse("2026-08-06T15:00:00Z"),
                ),
            ),
        )
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnConversationClick("conversation-1"))

        // When
        viewModel.onEvent(ChatUiEvent.OnRetryClick)

        // Then
        assertEquals(
            expected = SUGGESTION,
            actual = coordinator.startedRequests.single().message,
        )
        assertEquals(
            expected = "conversation-1",
            actual = coordinator.startedRequests.single().conversationId,
        )
    }

    @Test
    fun `GIVEN the day thread left for a new one WHEN reopening the day thread THEN its questions come back`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            chatSuggestions = listOf(SUGGESTION)
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("day-conversation"))

            // Then
            assertEquals(
                expected = "Gênesis 4-7",
                actual = viewModel.uiState.value.contextLabel,
            )
            assertEquals(
                expected = listOf(SUGGESTION),
                actual = viewModel.uiState.value.suggestions,
            )
        }

    @Test
    fun `GIVEN a chat opened from a chapter study WHEN it loads THEN asks for the context of that chapter`() =
        runTest(testDispatcher) {
            // Given
            entrySource = ChatEntrySource.CHAPTER_STUDY
            chapterBookId = "GEN"
            chapterNumber = 3

            // When
            createViewModel()

            // Then
            assertEquals(
                expected = listOf(
                    ChatNavRoute(
                        source = ChatEntrySource.CHAPTER_STUDY,
                        dayNumber = null,
                        weekNumber = null,
                        readingPlanType = null,
                        bookId = "GEN",
                        chapterNumber = 3,
                    ),
                ),
                actual = requestedContextRoutes,
            )
        }

    @Test
    fun `GIVEN several conversations of the chapter WHEN opening the chat THEN the most recently updated is resumed`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(
                genesis40Conversation().copy(
                    id = "older",
                    updatedAt = Instant.parse("2026-08-10T10:00:00Z"),
                ),
                genesis40Conversation().copy(updatedAt = Instant.parse("2026-08-12T10:00:00Z")),
                genesis40Conversation().copy(
                    id = "oldest",
                    updatedAt = Instant.parse("2026-08-09T10:00:00Z"),
                ),
            )

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN only conversations of other readings WHEN opening the chat of a chapter THEN a new one is started`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(
                chapterConversation(
                    id = "genesis-41",
                    chapter = genesis41,
                ),
                chapterConversation(
                    id = "exodus-40",
                    chapter = exodus40,
                ),
                conversation(planDay = readingPlanDay),
                conversation(planDay = readingPlanDay).copy(
                    id = "day-of-genesis-40",
                    chapter = genesis40,
                ),
                conversation(planDay = null).copy(id = "free"),
            )

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertTrue(repository.loadedConversationIds.isEmpty())
        }

    @Test
    fun `GIVEN a conversation labeled in another language WHEN opening the chat of its chapter THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(
                genesis40Conversation().copy(
                    title = "The cupbearer",
                    contextLabel = "Genesis 40",
                ),
            )

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN another chapter labeled as this one WHEN opening the chat THEN it is not resumed`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(
                chapterConversation(
                    id = "genesis-41",
                    chapter = genesis41,
                ).copy(
                    title = "Gênesis 40",
                    contextLabel = "Gênesis 40",
                ),
            )

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN a conversation about a single-chapter book WHEN opening the chat of its chapter THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            val jude1 = ChapterLocationModel(
                bookId = BookId.JUD,
                chapterNumber = 1,
            )
            repository.conversations.value = listOf(
                chapterConversation(
                    id = "jude-1",
                    chapter = jude1,
                ),
            )

            // When
            val viewModel = createChapterViewModel(jude1)

            // Then
            assertEquals(
                expected = "jude-1",
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a conversation of a chapter WHEN opening the chat of a day THEN a new one is started`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            repository.conversations.value = listOf(genesis40Conversation())

            // When
            val viewModel = createViewModel()

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN an open chapter chat WHEN the refreshed list brings its conversation THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertEquals(
                expected = listOf(GENESIS_40_ID),
                actual = repository.loadedConversationIds,
            )
        }

    @Test
    fun `GIVEN the history is open WHEN the chapter conversation is resumed late THEN the history stays open`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnHistoryClick)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertTrue(viewModel.uiState.value.history.isOpen)
        }

    @Test
    fun `GIVEN a resumed chapter conversation WHEN a newer one of the chapter syncs THEN the open one stays`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value += genesis40Conversation().copy(
                id = "newer",
                updatedAt = Instant.parse("2026-08-20T10:00:00Z"),
            )

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN text typed in a chapter chat WHEN its conversation syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que"))

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertEquals(
                expected = "Por que",
                actual = viewModel.uiState.value.input,
            )
        }

    @Test
    fun `GIVEN text typed and erased in a chapter chat WHEN its conversation syncs THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que"))
            viewModel.onEvent(ChatUiEvent.OnInputChanged(""))

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a restored draft in a chapter chat WHEN its conversation syncs THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to "Por que")
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a restored draft echoed back by the UI WHEN the chapter conversation syncs THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to "Por que")
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que"))

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a restored draft edited by the reader WHEN the chapter conversation syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to "Por que")
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que José"))

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN text typed in a day chat WHEN its conversation syncs THEN it is resumed`() = runTest(testDispatcher) {
        // Given
        chatContext = readingContext()
        val viewModel = createViewModel()
        viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que"))

        // When
        repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

        // Then
        assertEquals(
            expected = CONVERSATION_ID,
            actual = viewModel.uiState.value.activeConversationId,
        )
    }

    @Test
    fun `GIVEN an unaccepted question in a chapter chat WHEN an older thread syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertEquals(
                expected = QUESTION,
                actual = viewModel.uiState.value.pendingQuestion,
            )
        }

    @Test
    fun `GIVEN an unaccepted question in a day chat WHEN an older thread syncs THEN it does not take over`() =
        runTest(testDispatcher) {
            // Given
            chatContext = readingContext()
            val viewModel = createViewModel()
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN a resumed chapter conversation WHEN starting a new one THEN it is empty and context-free`() =
        runTest(testDispatcher) {
            // Given
            defaultSuggestions = listOf(STARTER)
            chatSuggestions = listOf(SUGGESTION)
            repository.messages.value = mapOf(GENESIS_40_ID to listOf(question()))
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)

            // When
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.contextLabel)
            assertTrue(
                viewModel.uiState.value.messages
                    .isEmpty(),
            )
            assertEquals(
                expected = listOf(STARTER),
                actual = viewModel.uiState.value.suggestions,
            )
        }

    @Test
    fun `GIVEN a new conversation started over the chapter one WHEN the list refreshes THEN it is not pulled back`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            repository.conversations.value = listOf(genesis40Conversation().copy(title = "José"))

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
        }

    @Test
    fun `GIVEN a question waiting to be accepted WHEN starting a new conversation THEN it stops showing`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // Then
            assertNull(viewModel.uiState.value.pendingQuestion)
            assertTrue(!viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a new conversation left a question behind WHEN the question is accepted THEN it is not pulled back`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            coordinator.accept(GENESIS_40_ID)
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.pendingQuestion)
            assertTrue(!viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a new conversation left a question behind WHEN the question fails THEN the failure is not shown`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            coordinator.fail(ChatSendFailureModel.Generic)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.failure)
            assertNull(viewModel.uiState.value.pendingQuestion)
        }

    @Test
    fun `GIVEN a new conversation started from a chapter WHEN sending THEN the question carries no reading`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            val request = coordinator.startedRequests.single()
            assertNull(request.context)
            assertNull(request.conversationId)
        }

    @Test
    fun `GIVEN a new conversation started before the reading WHEN it loads THEN it stays context-free`() =
        runTest(testDispatcher) {
            // Given
            val gate = CompletableDeferred<Unit>()
            contextGate = gate
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            gate.complete(Unit)

            // Then
            assertNull(viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN two conversations of the chapter WHEN deleting the resumed one THEN the other is not opened`() =
        runTest(testDispatcher) {
            // Given
            val other = genesis40Conversation().copy(
                id = "other",
                updatedAt = Instant.parse("2026-08-01T10:00:00Z"),
            )
            repository.conversations.value = listOf(genesis40Conversation(), other)
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnDeleteConversationClick(GENESIS_40_ID))

            // When
            viewModel.onEvent(ChatUiEvent.OnDeleteConfirm)
            repository.conversations.value = listOf(other)

            // Then
            assertEquals(
                expected = listOf(GENESIS_40_ID),
                actual = repository.deleted,
            )
            assertNull(viewModel.uiState.value.activeConversationId)
            assertTrue(
                viewModel.uiState.value.messages
                    .isEmpty(),
            )
        }

    @Test
    fun `GIVEN a draft of the chapter WHEN opening its chat THEN the composer is filled`() = runTest(testDispatcher) {
        // Given
        repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to "Por que")

        // When
        val viewModel = createChapterViewModel(genesis40)

        // Then
        assertEquals(
            expected = "Por que",
            actual = viewModel.uiState.value.input,
        )
    }

    @Test
    fun `GIVEN a draft of a chapter WHEN opening the chat of the next one THEN the composer is empty`() =
        runTest(testDispatcher) {
            // Given
            repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to "Por que")

            // When
            val viewModel = createChapterViewModel(genesis41)

            // Then
            assertEquals(
                expected = "",
                actual = viewModel.uiState.value.input,
            )
        }

    @Test
    fun `GIVEN a chapter without a conversation WHEN typing THEN the draft is saved in the chapter slot`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)

            // When
            viewModel.onEvent(ChatUiEvent.OnInputChanged("Por que"))
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = mapOf(GENESIS_40_DRAFT_KEY to "Por que"),
                actual = repository.drafts.value,
            )
        }

    @Test
    fun `GIVEN an accepted first question of a chapter WHEN typing THEN the draft goes to the conversation slot`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)
            coordinator.accept(GENESIS_40_ID)

            // When
            viewModel.onEvent(ChatUiEvent.OnInputChanged("E o padeiro"))
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = "E o padeiro",
                actual = repository.drafts.value[GENESIS_40_ID],
            )
            assertEquals(
                expected = "",
                actual = repository.drafts.value[GENESIS_40_DRAFT_KEY],
            )
        }

    @Test
    fun `GIVEN the chapter thread left for a new one WHEN reopening it THEN its context and questions come back`() =
        runTest(testDispatcher) {
            // Given
            defaultSuggestions = listOf(STARTER)
            chatSuggestions = listOf(SUGGESTION)
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick(GENESIS_40_ID))
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(
                expected = listOf(SUGGESTION, STARTER),
                actual = viewModel.uiState.value.suggestions,
            )
            assertEquals(
                expected = genesis40,
                actual = coordinator.startedRequests
                    .single()
                    .context
                    ?.chapter,
            )
        }

    @Test
    fun `GIVEN the chapter left for a new thread WHEN opening another chapter THEN its context does not come back`() =
        runTest(testDispatcher) {
            // Given
            defaultSuggestions = listOf(STARTER)
            chatSuggestions = listOf(SUGGESTION)
            repository.conversations.value = listOf(
                chapterConversation(
                    id = "genesis-41",
                    chapter = genesis41,
                ),
            )
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick("genesis-41"))
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(
                expected = listOf(STARTER),
                actual = viewModel.uiState.value.suggestions,
            )
            assertNull(coordinator.startedRequests.single().context)
        }

    @Test
    fun `GIVEN the chapter left for a new thread WHEN opening the one of a day THEN its context does not come back`() =
        runTest(testDispatcher) {
            // Given
            defaultSuggestions = listOf(STARTER)
            chatSuggestions = listOf(SUGGESTION)
            repository.conversations.value = listOf(conversation(planDay = readingPlanDay))
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnNewConversationClick)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(
                expected = listOf(STARTER),
                actual = viewModel.uiState.value.suggestions,
            )
            assertNull(coordinator.startedRequests.single().context)
        }

    @Test
    fun `GIVEN an answer streaming for another reading WHEN opening a chapter chat THEN only sending is blocked`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))

            // When
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.pendingQuestion)
            assertTrue(!viewModel.uiState.value.isThinking)
            assertTrue(viewModel.uiState.value.isAnswering)
            assertEquals(
                expected = 1,
                actual = coordinator.startedRequests.size,
            )
        }

    @Test
    fun `GIVEN a first question of another reading WHEN it is accepted THEN the chapter chat does not adopt it`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = null))
            val viewModel = createChapterViewModel(genesis40)

            // When
            coordinator.accept(EXODUS_40_ID)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.pendingQuestion)
        }

    @Test
    fun `GIVEN a chapter chat open during the answer of another reading WHEN it fails THEN it is not shown`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))
            val viewModel = createChapterViewModel(genesis40)

            // When
            coordinator.fail(ChatSendFailureModel.Generic)

            // Then
            assertNull(viewModel.uiState.value.failure)
            assertTrue(!viewModel.uiState.value.isAnswering)
        }

    @Test
    fun `GIVEN a limit failure of another reading WHEN opening the chat of a chapter THEN it is not shown`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))
            coordinator.fail(ChatSendFailureModel.LimitReached)

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertNull(viewModel.uiState.value.activeConversationId)
            assertNull(viewModel.uiState.value.failure)
            assertNull(viewModel.uiState.value.pendingQuestion)
        }

    @Test
    fun `GIVEN a stale limit failure of another reading WHEN a Pro reader opens a chapter THEN the input is enabled`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))
            coordinator.fail(ChatSendFailureModel.LimitReached)
            repository.quota.value = ChatQuotaModel(
                usedCount = 10,
                freeLimit = 10,
                isPro = true,
            )

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = ChatInputMode.ENABLED,
                actual = viewModel.uiState.value.inputMode,
            )
        }

    @Test
    fun `GIVEN a failure of another reading WHEN retrying in the chapter chat THEN its question is not sent again`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))
            coordinator.fail(ChatSendFailureModel.LimitReached)
            val viewModel = createChapterViewModel(genesis40)

            // When
            viewModel.onEvent(ChatUiEvent.OnRetryClick)

            // Then
            assertEquals(
                expected = 0,
                actual = coordinator.retryCount,
            )
            assertEquals(
                expected = 1,
                actual = coordinator.startedRequests.size,
            )
        }

    @Test
    fun `GIVEN a first question that failed before being accepted WHEN reopening the chapter THEN it can be retried`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = null).copy(context = chapterContext(genesis40)))
            coordinator.fail(ChatSendFailureModel.Generic)
            val viewModel = createChapterViewModel(genesis40)
            val failure = viewModel.uiState.value.failure

            // When
            viewModel.onEvent(ChatUiEvent.OnRetryClick)

            // Then
            assertEquals(
                expected = ChatSendFailureModel.Generic,
                actual = failure,
            )
            assertEquals(
                expected = 1,
                actual = coordinator.retryCount,
            )
        }

    @Test
    fun `GIVEN a rate-limited question WHEN the cooldown ends THEN it no longer shows as being answered`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(SUGGESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)
            coordinator.fail(ChatSendFailureModel.RateLimited(retryAfterSeconds = 2))

            // When
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = ChatInputMode.ENABLED,
                actual = viewModel.uiState.value.inputMode,
            )
            assertFalse(viewModel.uiState.value.isAnswering)
            assertNull(viewModel.uiState.value.pendingQuestion)
        }

    @Test
    fun `GIVEN a cooldown of another reading is over WHEN asking in the chapter chat THEN the question is sent`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = EXODUS_40_ID))
            coordinator.fail(ChatSendFailureModel.RateLimited(retryAfterSeconds = 1))
            coordinator.clearFailure()
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(
                expected = QUESTION,
                actual = coordinator.startedRequests.last().message,
            )
        }

    @Test
    fun `GIVEN a question still being sent to the chapter conversation WHEN opening the chat THEN it is shown`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(
                ChatSendRequestModel(
                    conversationId = GENESIS_40_ID,
                    message = QUESTION,
                    context = null,
                ),
            )
            repository.conversations.value = listOf(genesis40Conversation())

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertEquals(
                expected = QUESTION,
                actual = viewModel.uiState.value.pendingQuestion,
            )
            assertTrue(viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a failed question of the chapter conversation WHEN opening the chat THEN its failure is shown`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(
                ChatSendRequestModel(
                    conversationId = GENESIS_40_ID,
                    message = QUESTION,
                    context = null,
                ),
            )
            coordinator.fail(ChatSendFailureModel.LimitReached)
            repository.conversations.value = listOf(genesis40Conversation())

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = ChatSendFailureModel.LimitReached,
                actual = viewModel.uiState.value.failure,
            )
        }

    @Test
    fun `GIVEN a failed question of the chapter conversation WHEN it is resumed late THEN its failure is shown`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(
                ChatSendRequestModel(
                    conversationId = GENESIS_40_ID,
                    message = QUESTION,
                    context = null,
                ),
            )
            coordinator.fail(ChatSendFailureModel.Generic)
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = ChatSendFailureModel.Generic,
                actual = viewModel.uiState.value.failure,
            )
        }

    @Test
    fun `GIVEN a failed question of the resumed conversation WHEN retrying THEN it is sent again`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(
                ChatSendRequestModel(
                    conversationId = GENESIS_40_ID,
                    message = QUESTION,
                    context = null,
                ),
            )
            coordinator.fail(ChatSendFailureModel.Generic)
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)

            // When
            viewModel.onEvent(ChatUiEvent.OnRetryClick)

            // Then
            assertEquals(
                expected = 1,
                actual = coordinator.retryCount,
            )
        }

    @Test
    fun `GIVEN a chat reopened during its first question WHEN it is accepted THEN its conversation is resumed`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(
                ChatSendRequestModel(
                    conversationId = null,
                    message = QUESTION,
                    context = chapterContext(genesis40),
                ),
            )
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())
            coordinator.accept(GENESIS_40_ID)

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a chat reopened during its first question WHEN typing before it is accepted THEN both are kept`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = null).copy(context = chapterContext(genesis40)))
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(FOLLOW_UP))

            // When
            repository.conversations.value = listOf(genesis40Conversation())
            coordinator.accept(GENESIS_40_ID)
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertEquals(
                expected = FOLLOW_UP,
                actual = viewModel.uiState.value.input,
            )
            assertEquals(
                expected = FOLLOW_UP,
                actual = repository.drafts.value[GENESIS_40_ID],
            )
        }

    @Test
    fun `GIVEN a restored draft of the chapter WHEN its conversation syncs THEN the draft moves to it`() =
        runTest(testDispatcher) {
            // Given
            repository.drafts.value = mapOf(GENESIS_40_DRAFT_KEY to FOLLOW_UP)
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = FOLLOW_UP,
                actual = viewModel.uiState.value.input,
            )
            assertEquals(
                expected = mapOf(
                    GENESIS_40_DRAFT_KEY to "",
                    GENESIS_40_ID to FOLLOW_UP,
                ),
                actual = repository.drafts.value,
            )
        }

    @Test
    fun `GIVEN a conversation left during its cooldown WHEN reopening it THEN the cooldown runs and ends`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = GENESIS_40_ID))
            coordinator.fail(ChatSendFailureModel.RateLimited(retryAfterSeconds = 2))
            repository.conversations.value = listOf(genesis40Conversation())

            // When
            val viewModel = createChapterViewModel(genesis40)
            val inputModeOnOpen = viewModel.uiState.value.inputMode
            advanceUntilIdle()

            // Then
            assertEquals(
                expected = ChatInputMode.COOLDOWN,
                actual = inputModeOnOpen,
            )
            assertEquals(
                expected = ChatInputMode.ENABLED,
                actual = viewModel.uiState.value.inputMode,
            )
            assertNull(viewModel.uiState.value.failure)
        }

    @Test
    fun `GIVEN a first question WHEN it fails before being accepted THEN it no longer thinks`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.fail(ChatSendFailureModel.LimitReached)

            // Then
            assertFalse(viewModel.uiState.value.isThinking)
        }

    @Test
    fun `GIVEN a question sent before the reading WHEN it loads THEN the thread stays context-free`() =
        runTest(testDispatcher) {
            // Given
            val gate = CompletableDeferred<Unit>()
            contextGate = gate
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            gate.complete(Unit)

            // Then
            assertNull(viewModel.uiState.value.contextLabel)
        }

    @Test
    fun `GIVEN a chapter chat WHEN opening another reading from the history THEN the study questions leave`() =
        runTest(testDispatcher) {
            // Given
            chatSuggestions = listOf(SUGGESTION)
            defaultSuggestions = listOf(STARTER)
            repository.conversations.value = listOf(genesis40Conversation(), conversation(planDay = readingPlanDay))
            val viewModel = createChapterViewModel(genesis40)

            // When
            viewModel.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID))

            // Then
            assertEquals(
                expected = listOf(STARTER),
                actual = viewModel.uiState.value.suggestions,
            )
        }

    @Test
    fun `GIVEN an old failed first question WHEN the chapter conversation syncs THEN it is resumed`() =
        runTest(testDispatcher) {
            // Given
            coordinator.start(exodusRequest(conversationId = null).copy(context = chapterContext(genesis40)))
            coordinator.fail(ChatSendFailureModel.Generic)
            val viewModel = createChapterViewModel(genesis40)

            // When
            repository.conversations.value = listOf(genesis40Conversation())

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN a question in a conversation deleted elsewhere WHEN a new one accepts it THEN the chat follows it`() =
        runTest(testDispatcher) {
            // Given
            repository.conversations.value = listOf(genesis40Conversation())
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // When
            coordinator.accept("resent-conversation")

            // Then
            assertEquals(
                expected = "resent-conversation",
                actual = viewModel.uiState.value.activeConversationId,
            )
        }

    @Test
    fun `GIVEN an exhausted quota WHEN opening a chapter chat THEN its conversation opens with the input locked`() =
        runTest(testDispatcher) {
            // Given
            repository.quota.value = ChatQuotaModel(
                usedCount = 10,
                freeLimit = 10,
                isPro = false,
            )
            repository.conversations.value = listOf(genesis40Conversation())

            // When
            val viewModel = createChapterViewModel(genesis40)

            // Then
            assertEquals(
                expected = GENESIS_40_ID,
                actual = viewModel.uiState.value.activeConversationId,
            )
            assertEquals(
                expected = ChatInputMode.LOCKED,
                actual = viewModel.uiState.value.inputMode,
            )
        }

    @Test
    fun `GIVEN a signed-out reader WHEN asking in a chapter chat THEN it opens and login is asked`() =
        runTest(testDispatcher) {
            // Given
            authenticatedUserId.value = null
            val commands = mutableListOf<NavigationCommand>()
            backgroundScope.launch { navigator.commands.collect(commands::add) }
            val viewModel = createChapterViewModel(genesis40)
            viewModel.onEvent(ChatUiEvent.OnInputChanged(QUESTION))

            // When
            viewModel.onEvent(ChatUiEvent.OnSendClick)

            // Then
            assertEquals(
                expected = "Gênesis 40",
                actual = viewModel.uiState.value.contextLabel,
            )
            assertTrue(coordinator.startedRequests.isEmpty())
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.AiChat.key)),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN an answer about a reading WHEN reporting it THEN opens the form and tracks the click`() =
        runTest(testDispatcher) {
            // Given
            val commands = mutableListOf<NavigationCommand>()
            backgroundScope.launch { navigator.commands.collect(commands::add) }
            val viewModel = createViewModelWithAnswer(ANSWER)
            trackedEvents.clear()

            // When
            viewModel.onEvent(ChatUiEvent.OnReportClick("answer-1"))

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReportAiContentNavRoute(
                            source = AiContentSource.CHAT,
                            reference = "Gênesis 4-7",
                            content = ANSWER,
                        ),
                    ),
                ),
                actual = commands,
            )
            assertEquals(
                expected = listOf("ai_content_report_clicked" to mapOf<String, Any>("source" to "ai_chat")),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN an answer already reported WHEN reporting it THEN opens nothing and tracks the click`() =
        runTest(testDispatcher) {
            // Given
            reportedContents.value = setOf(ANSWER)
            val commands = mutableListOf<NavigationCommand>()
            backgroundScope.launch { navigator.commands.collect(commands::add) }
            val viewModel = createViewModelWithAnswer(ANSWER)
            trackedEvents.clear()

            // When
            viewModel.onEvent(ChatUiEvent.OnReportClick("answer-1"))

            // Then
            assertTrue(commands.isEmpty())
            assertEquals(
                expected = listOf("ai_content_report_clicked"),
                actual = trackedEvents.map { (name) -> name },
            )
        }

    @Test
    fun `GIVEN an open thread WHEN reporting a message that does not exist THEN opens nothing`() =
        runTest(testDispatcher) {
            // Given
            val commands = mutableListOf<NavigationCommand>()
            backgroundScope.launch { navigator.commands.collect(commands::add) }
            val viewModel = createViewModelWithAnswer(ANSWER)

            // When
            viewModel.onEvent(ChatUiEvent.OnReportClick("missing"))

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN an open thread WHEN a report is sent THEN the answer becomes reported without a new message`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModelWithAnswer(ANSWER)
            val reportedBefore = viewModel.uiState.value.messages
                .filter { it.isReported }

            // When
            reportedContents.value = setOf(ANSWER)

            // Then
            assertTrue(reportedBefore.isEmpty())
            assertEquals(
                expected = listOf("question-1" to false, "answer-1" to true),
                actual = viewModel.uiState.value.messages
                    .map { it.id to it.isReported },
            )
        }

    @Test
    fun `GIVEN a question with the same text as the answer WHEN it is reported THEN the question is not`() =
        runTest(testDispatcher) {
            // Given
            val viewModel = createViewModelWithAnswer(SUGGESTION)

            // When
            reportedContents.value = setOf(SUGGESTION)

            // Then
            assertEquals(
                expected = listOf("question-1" to false, "answer-1" to true),
                actual = viewModel.uiState.value.messages
                    .map { it.id to it.isReported },
            )
        }

    private fun createViewModelWithAnswer(content: String): ChatViewModel {
        repository.conversations.value = listOf(conversation(planDay = null))
        repository.messages.value = mapOf(
            CONVERSATION_ID to listOf(
                question(),
                answer(
                    content = content,
                    isStreaming = false,
                ),
            ),
        )
        return createViewModel().also { it.onEvent(ChatUiEvent.OnConversationClick(CONVERSATION_ID)) }
    }

    private fun streamAnswer(tokens: List<String>) {
        tokens.forEach { content ->
            repository.messages.value = mapOf(
                CONVERSATION_ID to listOf(
                    question(),
                    answer(
                        content = content,
                        isStreaming = true,
                    ),
                ),
            )
        }
    }

    private fun question(): ChatMessageModel = ChatMessageModel(
        id = "question-1",
        role = ChatRoleModel.USER,
        content = SUGGESTION,
        quotes = emptyList(),
        isStreaming = false,
        isFailed = false,
        createdAt = Instant.parse("2026-08-06T15:00:00Z"),
    )

    private fun answer(
        content: String,
        isStreaming: Boolean,
    ): ChatMessageModel = ChatMessageModel(
        id = "answer-1",
        role = ChatRoleModel.ASSISTANT,
        content = content,
        quotes = emptyList(),
        isStreaming = isStreaming,
        isFailed = false,
        createdAt = Instant.parse("2026-08-06T15:00:01Z"),
    )

    private fun createViewModelWithSuggestion(): ChatViewModel {
        entrySource = ChatEntrySource.DAY_STUDY_QUESTIONS
        chatContext = readingContext()
        chatSuggestions = listOf(SUGGESTION)
        return createViewModel()
    }

    private fun conversation(planDay: ChatPlanDayModel?): ChatConversationModel = ChatConversationModel(
        id = "day-conversation",
        title = "Gênesis 4-7",
        preview = SUGGESTION,
        contextLabel = "Gênesis 4-7",
        planDay = planDay,
        chapter = null,
        updatedAt = Instant.parse("2026-08-11T10:00:00Z"),
    )

    private fun chapterConversation(
        id: String,
        chapter: ChapterLocationModel,
    ): ChatConversationModel = conversation(planDay = null).copy(
        id = id,
        chapter = chapter,
    )

    private fun genesis40Conversation(): ChatConversationModel = chapterConversation(
        id = GENESIS_40_ID,
        chapter = genesis40,
    )

    private fun exodusRequest(conversationId: String?): ChatSendRequestModel = ChatSendRequestModel(
        conversationId = conversationId,
        message = "O que era o tabernáculo?",
        context = chapterContext(exodus40),
    )

    private fun createChapterViewModel(chapter: ChapterLocationModel): ChatViewModel {
        entrySource = ChatEntrySource.CHAPTER_STUDY
        chatContext = chapterContext(chapter)
        return createViewModel()
    }

    private fun chapterContext(chapter: ChapterLocationModel): ChatContextModel = ChatContextModel(
        label = "Gênesis ${chapter.chapterNumber}",
        passages = emptyList(),
        planDay = null,
        chapter = chapter,
    )

    private fun readingContext(): ChatContextModel = ChatContextModel(
        label = "Gênesis 4-7",
        passages = emptyList(),
        planDay = readingPlanDay,
        chapter = null,
    )

    private fun createViewModel(scope: CoroutineScope = CoroutineScope(testDispatcher)): ChatViewModel = ChatViewModel(
        draftAutosave = ChatDraftAutosave(
            saveDraft = SaveChatDraftUseCase(repository),
            observeDraft = ObserveChatDraftUseCase(repository),
            applicationScope = ApplicationScope(scope),
        ),
        answerWait = ChatAnswerWait(),
        route = ChatNavRoute(
            source = entrySource,
            dayNumber = null,
            weekNumber = null,
            readingPlanType = null,
            bookId = chapterBookId,
            chapterNumber = chapterNumber,
        ),
        observeAuthenticatedUserId = { authenticatedUserId },
        getDefaultSuggestions = { defaultSuggestions },
        useCases = ChatUseCases(
            observeConversations = ObserveChatConversationsUseCase(repository),
            observeMessages = ObserveChatMessagesUseCase(repository),
            observeQuota = ObserveChatQuotaUseCase(repository),
            syncRemoteChanges = SyncChatRemoteChangesUseCase(FakeChatSyncCoordinator()),
            refreshConversations = RefreshChatConversationsUseCase(repository),
            loadMessages = LoadChatMessagesUseCase(repository),
            refreshQuota = RefreshChatQuotaUseCase(repository),
            renameConversation = RenameChatConversationUseCase(repository),
            deleteConversation = DeleteChatConversationUseCase(repository),
            getSuggestions = { chatSuggestions },
            observeDraft = ObserveChatDraftUseCase(repository),
            getContext = { route ->
                requestedContextRoutes += route
                contextGate?.await()
                chatContext
            },
            observeReportedAiContent = { reportedContents },
        ),
        coordinator = coordinator,
        messageUiMapper = ChatMessageUiMapper(),
        conversationGroupMapper = ChatConversationGroupMapper(),
        navigator = navigator,
        trackEvent = { name, params -> trackedEvents += name to params },
    )

    private companion object {
        const val SUGGESTION = "Por que Caim matou Abel?"
        const val ANSWER = "Caim matou Abel por inveja."
        const val STARTER = "Resuma esta leitura"
        const val DAY_DRAFT_KEY = "day:CHRONOLOGICAL:1:4"
        const val CONVERSATION_ID = "day-conversation"
        const val QUESTION = "Por que o copeiro esqueceu José?"
        const val FOLLOW_UP = "E o padeiro?"
        const val GENESIS_40_ID = "genesis-40"
        const val GENESIS_40_DRAFT_KEY = "chapter:GEN:40"
        const val EXODUS_40_ID = "exodus-40"
    }
}
