package com.quare.bibleplanner.feature.chat.data.datasource

import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.feature.chat.data.mapper.ChatEntityMapper
import com.quare.bibleplanner.feature.chat.data.mapper.ChatQuoteMapper
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuoteModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class ChatLocalDataSourceImplTest {
    private val updatedAt = Instant.parse("2026-08-14T12:00:00Z")
    private val firstQuote = ChatQuoteModel(
        start = 19,
        end = 39,
        reference = "Gênesis 4:7",
    )
    private val secondQuote = ChatQuoteModel(
        start = 42,
        end = 53,
        reference = null,
    )
    private lateinit var dao: FakeChatDao
    private lateinit var dataSource: ChatLocalDataSourceImpl

    @BeforeTest
    fun setUp() {
        dao = FakeChatDao()
        dataSource = ChatLocalDataSourceImpl(
            chatDao = dao,
            mapper = ChatEntityMapper(),
            quoteMapper = ChatQuoteMapper(),
        )
    }

    @Test
    fun `GIVEN a saved conversation WHEN observing the conversations THEN reads it back`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))

        // When
        val conversations = dataSource.observeConversations().first()

        // Then
        assertEquals(
            expected = listOf(conversation("conversation-1")),
            actual = conversations,
        )
    }

    @Test
    fun `GIVEN cached conversations WHEN replacing them THEN only the new list is left`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))

        // When
        dataSource.replaceConversations(listOf(conversation("conversation-2")))

        // Then
        assertEquals(
            expected = listOf("conversation-2"),
            actual = dataSource.observeConversations().first().map(ChatConversationModel::id),
        )
    }

    @Test
    fun `GIVEN a saved message WHEN observing its conversation THEN reads it back`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = message("question-1"),
        )

        // When
        val messages = dataSource.observeMessages("conversation-1").first()

        // Then
        assertEquals(
            expected = listOf(message("question-1")),
            actual = messages,
        )
    }

    @Test
    fun `GIVEN a cached thread WHEN replacing its messages THEN only the new messages are left`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = message("question-1"),
        )

        // When
        dataSource.replaceMessages(
            conversationId = "conversation-1",
            messages = listOf(message("question-2"), message("answer-2")),
        )

        // Then
        assertEquals(
            expected = listOf("question-2", "answer-2"),
            actual = dataSource.observeMessages("conversation-1").first().map(ChatMessageModel::id),
        )
    }

    @Test
    fun `GIVEN a cached message WHEN deleting it THEN it leaves the thread`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = message("question-1"),
        )

        // When
        dataSource.deleteMessage("question-1")

        // Then
        assertTrue(dataSource.observeMessages("conversation-1").first().isEmpty())
    }

    @Test
    fun `GIVEN a cached conversation WHEN deleting it THEN it leaves the list`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))

        // When
        dataSource.deleteConversation("conversation-1")

        // Then
        assertTrue(dataSource.observeConversations().first().isEmpty())
    }

    @Test
    fun `GIVEN cached chats WHEN deleting everything THEN nothing is left`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = message("question-1"),
        )

        // When
        dataSource.deleteAll()

        // Then
        assertTrue(dataSource.observeConversations().first().isEmpty())
        assertTrue(dataSource.observeMessages("conversation-1").first().isEmpty())
    }

    @Test
    fun `GIVEN an answer with saved quotes WHEN observing its conversation THEN it carries them in order`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote, secondQuote)),
        )

        // When
        val messages = dataSource.observeMessages("conversation-1").first()

        // Then
        assertEquals(
            expected = listOf(answer("answer-1").copy(quotes = listOf(firstQuote, secondQuote))),
            actual = messages,
        )
    }

    @Test
    fun `GIVEN quote rows stored out of order WHEN observing THEN the quotes come by position`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dao.quotes.value = listOf(
            quoteEntity(
                position = 1,
                quote = secondQuote,
            ),
            quoteEntity(
                position = 0,
                quote = firstQuote,
            ),
        )

        // When
        val messages = dataSource.observeMessages("conversation-1").first()

        // Then
        assertEquals(
            expected = listOf(firstQuote, secondQuote),
            actual = messages.single().quotes,
        )
    }

    @Test
    fun `GIVEN a question and an answer with quotes WHEN observing THEN only the answer has them`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = message("question-1"),
        )
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )

        // When
        val messages = dataSource.observeMessages("conversation-1").first()

        // Then
        assertEquals(
            expected = mapOf(
                "question-1" to emptyList(),
                "answer-1" to listOf(firstQuote),
            ),
            actual = messages.associate { message -> message.id to message.quotes },
        )
    }

    @Test
    fun `GIVEN a message saved carrying quotes WHEN observing THEN it has none until they are saved`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )

        // When
        val messages = dataSource.observeMessages("conversation-1").first()

        // Then
        assertTrue(messages.single().quotes.isEmpty())
    }

    @Test
    fun `GIVEN an answer with saved quotes WHEN saving the message again THEN the quotes are kept`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote, secondQuote)),
        )

        // When
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(content = "Deus avisou Caim sobre o pecado."),
        )

        // Then
        val saved = dataSource.observeMessages("conversation-1").first().single()
        assertEquals(
            expected = "Deus avisou Caim sobre o pecado.",
            actual = saved.content,
        )
        assertEquals(
            expected = listOf(firstQuote, secondQuote),
            actual = saved.quotes,
        )
    }

    @Test
    fun `GIVEN an answer with saved quotes WHEN replacing the thread with it THEN the quotes are kept`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote, secondQuote)),
        )

        // When
        dataSource.replaceMessages(
            conversationId = "conversation-1",
            messages = listOf(message("question-1"), answer("answer-1")),
        )

        // Then
        assertEquals(
            expected = mapOf(
                "question-1" to emptyList(),
                "answer-1" to listOf(firstQuote, secondQuote),
            ),
            actual = dataSource
                .observeMessages("conversation-1")
                .first()
                .associate { message -> message.id to message.quotes },
        )
    }

    @Test
    fun `GIVEN an answer an older snapshot dropped WHEN it comes back THEN it has its quotes again`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )
        dataSource.replaceMessages(
            conversationId = "conversation-1",
            messages = listOf(message("question-1")),
        )

        // When
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )

        // Then
        assertEquals(
            expected = listOf(firstQuote),
            actual = dataSource
                .observeMessages("conversation-1")
                .first()
                .single { message -> message.id == "answer-1" }
                .quotes,
        )
    }

    @Test
    fun `GIVEN two answers with quotes WHEN saving new quotes for one THEN only its quotes are replaced`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-2"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote, secondQuote)),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-2").copy(quotes = listOf(firstQuote)),
        )

        // When
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(secondQuote)),
        )

        // Then
        assertEquals(
            expected = mapOf(
                "answer-1" to listOf(secondQuote),
                "answer-2" to listOf(firstQuote),
            ),
            actual = dataSource
                .observeMessages("conversation-1")
                .first()
                .associate { message -> message.id to message.quotes },
        )
    }

    @Test
    fun `GIVEN an answer with saved quotes WHEN saving an empty list for it THEN it has no quotes`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )

        // When
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = emptyList()),
        )

        // Then
        assertTrue(
            dataSource
                .observeMessages("conversation-1")
                .first()
                .single()
                .quotes
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN answers with quotes in two conversations WHEN observing one THEN it shows only its own`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveMessage(
            conversationId = "conversation-2",
            message = answer("answer-2"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-2",
            message = answer("answer-2").copy(quotes = listOf(secondQuote)),
        )

        // When
        val messages = dataSource.observeMessages("conversation-2").first()

        // Then
        assertEquals(
            expected = listOf(answer("answer-2").copy(quotes = listOf(secondQuote))),
            actual = messages,
        )
    }

    @Test
    fun `GIVEN a deleted answer that had quotes WHEN it is saved again THEN its quotes are gone`() = runTest {
        // Given
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )
        dataSource.deleteMessage("answer-1")

        // When
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )

        // Then
        assertTrue(
            dataSource
                .observeMessages("conversation-1")
                .first()
                .single()
                .quotes
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN a deleted conversation WHEN its answer is saved again THEN its quotes are gone`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )
        dataSource.deleteConversation("conversation-1")

        // When
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )

        // Then
        assertTrue(
            dataSource
                .observeMessages("conversation-1")
                .first()
                .single()
                .quotes
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN everything was deleted WHEN an answer is saved again THEN its quotes are gone`() = runTest {
        // Given
        dataSource.saveConversation(conversation("conversation-1"))
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )
        dataSource.saveAnswer(
            conversationId = "conversation-1",
            message = answer("answer-1").copy(quotes = listOf(firstQuote)),
        )
        dataSource.deleteAll()

        // When
        dataSource.saveMessage(
            conversationId = "conversation-1",
            message = answer("answer-1"),
        )

        // Then
        assertTrue(
            dataSource
                .observeMessages("conversation-1")
                .first()
                .single()
                .quotes
                .isEmpty(),
        )
    }

    private fun conversation(id: String): ChatConversationModel = ChatConversationModel(
        id = id,
        title = "Caim e Abel",
        preview = "Por que Caim matou Abel?",
        contextLabel = null,
        planDay = null,
        chapter = null,
        updatedAt = updatedAt,
    )

    private fun message(id: String): ChatMessageModel = ChatMessageModel(
        id = id,
        role = ChatRoleModel.USER,
        content = "Por que Caim matou Abel?",
        quotes = emptyList(),
        isStreaming = false,
        isFailed = false,
        createdAt = updatedAt,
    )

    private fun answer(id: String): ChatMessageModel = ChatMessageModel(
        id = id,
        role = ChatRoleModel.ASSISTANT,
        content = "Deus avisou Caim: “o pecado jaz à porta” (Gênesis 4:7).",
        quotes = emptyList(),
        isStreaming = false,
        isFailed = false,
        createdAt = updatedAt,
    )

    private fun quoteEntity(
        position: Int,
        quote: ChatQuoteModel,
    ): ChatMessageQuoteEntity = ChatMessageQuoteEntity(
        id = position.toLong() + 1,
        messageId = "answer-1",
        position = position,
        startIndex = quote.start,
        endIndex = quote.end,
        reference = quote.reference,
    )
}
