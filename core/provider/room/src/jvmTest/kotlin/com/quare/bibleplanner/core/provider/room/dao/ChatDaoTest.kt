package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatDraftEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.core.provider.room.relation.ChatMessageWithQuotes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ChatDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: ChatDao
    private val answer = message(
        id = "answer",
        isFromUser = false,
    )
    private val otherAnswer = message(
        id = "other-answer",
        isFromUser = false,
    )
    private val foreignAnswer = message(
        id = "foreign-answer",
        isFromUser = false,
    ).copy(conversationId = OTHER_CONVERSATION_ID)

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.chatDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN conversations WHEN replacing them THEN keeps only the new ones newest first`() = runTest {
        // Given
        dao.upsertConversations(
            listOf(
                conversation(
                    id = "gone",
                    updatedAt = 1L,
                ),
            ),
        )

        // When
        dao.replaceConversations(
            listOf(
                conversation(
                    id = "older",
                    updatedAt = 2L,
                ),
                conversation(
                    id = "newer",
                    updatedAt = 3L,
                ),
            ),
        )

        // Then
        assertEquals(
            expected = listOf("newer", "older"),
            actual = dao.observeConversations().first().map { it.id },
        )
    }

    @Test
    fun `GIVEN conversations WHEN replacing them with none THEN deletes them all`() = runTest {
        // Given
        dao.upsertConversations(
            listOf(
                conversation(
                    id = "gone",
                    updatedAt = 1L,
                ),
            ),
        )

        // When
        dao.replaceConversations(emptyList())

        // Then
        assertTrue(dao.observeConversations().first().isEmpty())
    }

    @Test
    fun `GIVEN messages WHEN replacing them THEN keeps the new ones with the question before its answer`() = runTest {
        // Given
        dao.upsertConversations(
            listOf(
                conversation(
                    id = CONVERSATION_ID,
                    updatedAt = 1L,
                ),
            ),
        )
        dao.upsertMessages(
            listOf(
                message(
                    id = "gone",
                    isFromUser = true,
                ),
            ),
        )

        // When
        dao.replaceMessages(
            conversationId = CONVERSATION_ID,
            messages = listOf(
                message(
                    id = "answer",
                    isFromUser = false,
                ),
                message(
                    id = "question",
                    isFromUser = true,
                ),
            ),
        )

        // Then
        assertEquals(
            expected = listOf("question", "answer"),
            actual = dao.observeMessages(CONVERSATION_ID).first().map { it.id },
        )
    }

    @Test
    fun `GIVEN messages WHEN replacing them with none THEN deletes the conversation messages`() = runTest {
        // Given
        dao.upsertConversations(
            listOf(
                conversation(
                    id = CONVERSATION_ID,
                    updatedAt = 1L,
                ),
            ),
        )
        dao.upsertMessages(
            listOf(
                message(
                    id = "question",
                    isFromUser = true,
                ),
            ),
        )

        // When
        dao.replaceMessages(
            conversationId = CONVERSATION_ID,
            messages = emptyList(),
        )

        // Then
        assertTrue(dao.observeMessages(CONVERSATION_ID).first().isEmpty())
    }

    @Test
    fun `GIVEN conversations WHEN deleting all THEN none is left`() = runTest {
        // Given
        dao.upsertConversations(
            listOf(
                conversation(
                    id = CONVERSATION_ID,
                    updatedAt = 1L,
                ),
            ),
        )

        // When
        dao.deleteAll()

        // Then
        assertTrue(dao.observeConversations().first().isEmpty())
    }

    @Test
    fun `GIVEN a pending draft WHEN applying a remote one THEN keeps the local draft`() = runTest {
        // Given
        val draftDao = database.chatDraftDao()
        val draft = ChatDraftEntity(
            threadKey = CONVERSATION_ID,
            content = "Local draft",
            updatedAtEpochMillis = 10L,
            isPendingSync = true,
        )
        draftDao.upsertDraft(draft)

        // When
        draftDao.applyRemoteDraft(
            threadKey = CONVERSATION_ID,
            content = "Remote draft",
            remoteUpdatedAt = 20L,
        )

        // Then
        assertEquals(
            expected = draft,
            actual = draftDao.getDraft(CONVERSATION_ID),
        )
    }

    @Test
    fun `GIVEN quotes in two conversations WHEN observing the quotes of one THEN emits only its own`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = foreignAnswer,
            positions = listOf(0),
        )

        // When
        val quotes = dao.observeQuotes(CONVERSATION_ID).first()

        // Then
        assertEquals(
            expected = listOf(answer.id to 0, answer.id to 1),
            actual = quotes.map { it.messageId to it.position },
        )
    }

    @Test
    fun `GIVEN quotes inserted out of order WHEN observing them THEN each message carries all of its own`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = otherAnswer,
            positions = listOf(1, 0),
        )
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(2, 0, 1),
        )

        // When
        val rows = dao.observeMessagesWithQuotes(CONVERSATION_ID).first()

        // Then
        assertEquals(
            expected = mapOf(
                answer.id to setOf(0, 1, 2),
                otherAnswer.id to setOf(0, 1),
            ),
            actual = rows
                .filter { row -> row.quotes.isNotEmpty() }
                .associate { row -> row.message.id to row.quotes.map(ChatMessageQuoteEntity::position).toSet() },
        )
    }

    @Test
    fun `GIVEN an observer of a conversation without quotes WHEN a quote is inserted THEN emits it`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = emptyList(),
        )
        val emissions = Channel<List<ChatMessageQuoteEntity>>(Channel.UNLIMITED)
        backgroundScope.launch { dao.observeQuotes(CONVERSATION_ID).collect(emissions::send) }
        val initial = emissions.receive()

        // When
        dao.insertQuotes(
            listOf(
                quote(
                    messageId = answer.id,
                    position = 0,
                ),
            ),
        )

        // Then
        assertTrue(initial.isEmpty())
        assertEquals(
            expected = listOf(answer.id to 0),
            actual = emissions.receiveAsFlow().first { it.isNotEmpty() }.map { it.messageId to it.position },
        )
    }

    @Test
    fun `GIVEN a quote without a reference WHEN inserting it THEN stores it as it is`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = emptyList(),
        )
        val quote = ChatMessageQuoteEntity(
            id = 0,
            messageId = answer.id,
            position = 3,
            startIndex = 12,
            endIndex = 48,
            reference = null,
        )

        // When
        dao.insertQuotes(listOf(quote))

        // Then
        assertEquals(
            expected = listOf(quote),
            actual = dao.observeQuotes(CONVERSATION_ID).first().map { it.copy(id = 0) },
        )
    }

    @Test
    fun `GIVEN a quote with a reference WHEN inserting it THEN stores the reference`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = emptyList(),
        )
        val quote = quote(
            messageId = answer.id,
            position = 0,
        )

        // When
        dao.insertQuotes(listOf(quote))

        // Then
        assertEquals(
            expected = listOf(REFERENCE),
            actual = dao.observeQuotes(CONVERSATION_ID).first().map { it.reference },
        )
    }

    @Test
    fun `GIVEN a message not saved yet WHEN inserting a quote of it THEN it shows once the message is saved`() =
        runTest {
            // Given
            insertMessageWithQuotes(
                message = otherAnswer,
                positions = emptyList(),
            )
            val early = quote(
                messageId = answer.id,
                position = 0,
            )
            dao.insertQuotes(listOf(early))

            // When
            val quotes = quotesAfterRestoring(answer)

            // Then
            assertEquals(
                expected = listOf(answer.id to 0),
                actual = quotes,
            )
        }

    @Test
    fun `GIVEN quotes of two messages WHEN replacing the quotes of one THEN replaces only its own`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1, 2),
        )
        insertMessageWithQuotes(
            message = otherAnswer,
            positions = listOf(0, 1),
        )
        val replacement = quote(
            messageId = answer.id,
            position = 5,
        )

        // When
        dao.replaceQuotes(
            messageId = answer.id,
            quotes = listOf(replacement),
        )

        // Then
        assertEquals(
            expected = listOf(answer.id to 5, otherAnswer.id to 0, otherAnswer.id to 1),
            actual = dao.observeQuotes(CONVERSATION_ID).first().map { it.messageId to it.position },
        )
    }

    @Test
    fun `GIVEN quotes passed with a repeated id already in use WHEN replacing THEN inserts them all with fresh ids`() =
        runTest {
            // Given
            insertMessageWithQuotes(
                message = otherAnswer,
                positions = listOf(0),
            )
            val usedId = dao
                .observeQuotes(CONVERSATION_ID)
                .first()
                .single()
                .id
            insertMessageWithQuotes(
                message = answer,
                positions = emptyList(),
            )
            val quotes = listOf(0, 1).map { position ->
                quote(
                    messageId = answer.id,
                    position = position,
                ).copy(id = usedId)
            }

            // When
            dao.replaceQuotes(
                messageId = answer.id,
                quotes = quotes,
            )

            // Then
            val stored = dao.observeQuotes(CONVERSATION_ID).first()
            assertEquals(
                expected = listOf(answer.id to 0, answer.id to 1, otherAnswer.id to 0),
                actual = stored.map { it.messageId to it.position },
            )
            assertEquals(
                expected = 3,
                actual = stored.map { it.id }.toSet().size,
            )
            assertEquals(
                expected = usedId,
                actual = stored.last().id,
            )
        }

    @Test
    fun `GIVEN a message with quotes WHEN replacing them with none THEN leaves it without quotes`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        val noQuotes = emptyList<ChatMessageQuoteEntity>()

        // When
        dao.replaceQuotes(
            messageId = answer.id,
            quotes = noQuotes,
        )

        // Then
        assertTrue(dao.observeQuotes(CONVERSATION_ID).first().isEmpty())
    }

    @Test
    fun `GIVEN quotes of two messages WHEN deleting the quotes of one THEN keeps the ones of the other`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = otherAnswer,
            positions = listOf(0),
        )

        // When
        dao.deleteQuotesOf(answer.id)

        // Then
        assertEquals(
            expected = listOf(otherAnswer.id to 0),
            actual = dao.observeQuotes(CONVERSATION_ID).first().map { it.messageId to it.position },
        )
    }

    @Test
    fun `GIVEN a message with quotes WHEN upserting it with a new content THEN keeps its quotes`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        val before = dao.observeQuotes(CONVERSATION_ID).first()
        val refreshed = answer.copy(content = "Refreshed from the server")

        // When
        dao.upsertMessages(listOf(refreshed))

        // Then
        assertEquals(
            expected = listOf(refreshed),
            actual = dao.observeMessages(CONVERSATION_ID).first(),
        )
        assertEquals(
            expected = 2,
            actual = before.size,
        )
        assertEquals(
            expected = before,
            actual = dao.observeQuotes(CONVERSATION_ID).first(),
        )
    }

    @Test
    fun `GIVEN messages with quotes WHEN replacing the messages THEN keeps the quotes of the ones still listed`() =
        runTest {
            // Given
            insertMessageWithQuotes(
                message = answer,
                positions = listOf(0, 1),
            )
            insertMessageWithQuotes(
                message = otherAnswer,
                positions = listOf(0),
            )
            val before = dao.observeQuotes(CONVERSATION_ID).first()
            val refreshed = listOf(
                answer.copy(content = "Refreshed from the server"),
                otherAnswer,
                message(
                    id = "new-question",
                    isFromUser = true,
                ),
            )

            // When
            dao.replaceMessages(
                conversationId = CONVERSATION_ID,
                messages = refreshed,
            )

            // Then
            assertEquals(
                expected = 3,
                actual = before.size,
            )
            assertEquals(
                expected = before,
                actual = dao.observeQuotes(CONVERSATION_ID).first(),
            )
        }

    @Test
    fun `GIVEN messages with quotes WHEN a snapshot leaves one out THEN its quotes come back with it`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = otherAnswer,
            positions = listOf(0),
        )
        val refreshed = listOf(otherAnswer)

        // When
        dao.replaceMessages(
            conversationId = CONVERSATION_ID,
            messages = refreshed,
        )

        // Then
        assertEquals(
            expected = setOf(answer.id to 0, answer.id to 1, otherAnswer.id to 0),
            actual = quotesAfterRestoring(answer).toSet(),
        )
    }

    @Test
    fun `GIVEN messages with quotes WHEN a snapshot has none THEN their quotes come back with them`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        val noMessages = emptyList<ChatMessageEntity>()

        // When
        dao.replaceMessages(
            conversationId = CONVERSATION_ID,
            messages = noMessages,
        )

        // Then
        assertEquals(
            expected = setOf(answer.id to 0, answer.id to 1),
            actual = quotesAfterRestoring(answer).toSet(),
        )
    }

    @Test
    fun `GIVEN messages with quotes WHEN deleting one message for good THEN deletes only its quotes`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = otherAnswer,
            positions = listOf(0),
        )

        // When
        dao.deleteMessageWithQuotes(answer.id)

        // Then
        assertEquals(
            expected = listOf(otherAnswer.id to 0),
            actual = quotesAfterRestoring(answer),
        )
    }

    @Test
    fun `GIVEN two conversations with quotes WHEN a snapshot drops the messages of one THEN the quotes come back`() =
        runTest {
            // Given
            insertMessageWithQuotes(
                message = answer,
                positions = listOf(0, 1),
            )
            insertMessageWithQuotes(
                message = foreignAnswer,
                positions = listOf(0),
            )

            // When
            dao.deleteMessagesOf(CONVERSATION_ID)

            // Then
            assertEquals(
                expected = setOf(answer.id to 0, answer.id to 1),
                actual = quotesAfterRestoring(answer).toSet(),
            )
            assertEquals(
                expected = listOf(foreignAnswer.id to 0),
                actual = dao.observeQuotes(OTHER_CONVERSATION_ID).first().map { it.messageId to it.position },
            )
        }

    @Test
    fun `GIVEN two conversations with quotes WHEN deleting one for good THEN deletes only its quotes`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = foreignAnswer,
            positions = listOf(0),
        )

        // When
        dao.deleteConversationWithQuotes(CONVERSATION_ID)

        // Then
        assertTrue(quotesAfterRestoring(answer).isEmpty())
        assertEquals(
            expected = listOf(foreignAnswer.id to 0),
            actual = dao.observeQuotes(OTHER_CONVERSATION_ID).first().map { it.messageId to it.position },
        )
    }

    @Test
    fun `GIVEN conversations with quotes WHEN deleting all THEN no quote is left`() = runTest {
        // Given
        insertMessageWithQuotes(
            message = answer,
            positions = listOf(0, 1),
        )
        insertMessageWithQuotes(
            message = foreignAnswer,
            positions = listOf(0),
        )

        // When
        dao.deleteAll()

        // Then
        assertTrue(quotesAfterRestoring(answer).isEmpty())
        assertFalse(quotesAfterRestoring(foreignAnswer).any())
    }

    private fun conversation(
        id: String,
        updatedAt: Long,
    ): ChatConversationEntity = ChatConversationEntity(
        id = id,
        title = "Conversation $id",
        preview = null,
        contextLabel = "Genesis 1",
        dayNumber = 1,
        weekNumber = 1,
        readingPlanType = "BOOKS",
        chapterBookId = null,
        chapterNumber = null,
        updatedAtEpochMillis = updatedAt,
    )

    private fun message(
        id: String,
        isFromUser: Boolean,
    ): ChatMessageEntity = ChatMessageEntity(
        id = id,
        conversationId = CONVERSATION_ID,
        isFromUser = isFromUser,
        content = "Message $id",
        isFailed = false,
        createdAtEpochMillis = 1L,
    )

    private fun quote(
        messageId: String,
        position: Int,
    ): ChatMessageQuoteEntity = ChatMessageQuoteEntity(
        id = 0,
        messageId = messageId,
        position = position,
        startIndex = position * 10,
        endIndex = position * 10 + 5,
        reference = REFERENCE,
    )

    private suspend fun insertMessageWithQuotes(
        message: ChatMessageEntity,
        positions: List<Int>,
    ) {
        dao.upsertConversations(
            listOf(
                conversation(
                    id = message.conversationId,
                    updatedAt = 1L,
                ),
            ),
        )
        dao.upsertMessages(listOf(message))
        dao.insertQuotes(
            positions.map { position ->
                quote(
                    messageId = message.id,
                    position = position,
                )
            },
        )
    }

    // observeQuotes reads through the messages, so a quote left behind by a deleted message would stay hidden: the
    // message (and its conversation) is put back first, which brings any such row back into the result.
    private suspend fun quotesAfterRestoring(message: ChatMessageEntity): List<Pair<String, Int>> {
        insertMessageWithQuotes(
            message = message,
            positions = emptyList(),
        )
        return dao.observeQuotes(message.conversationId).first().map { it.messageId to it.position }
    }

    private fun ChatDao.observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        observeMessagesWithQuotes(conversationId).map { rows -> rows.map(ChatMessageWithQuotes::message) }

    // Why: a fixed order to compare against; the order the chat shows them in is ChatQuoteMapper's, tested there.
    private fun ChatDao.observeQuotes(conversationId: String): Flow<List<ChatMessageQuoteEntity>> =
        observeMessagesWithQuotes(conversationId).map { rows ->
            rows
                .sortedBy { row -> row.message.id }
                .flatMap { row -> row.quotes.sortedBy(ChatMessageQuoteEntity::position) }
        }

    private companion object {
        const val CONVERSATION_ID = "conversation-1"
        const val OTHER_CONVERSATION_ID = "conversation-2"
        const val REFERENCE = "John 3:16"
    }
}
