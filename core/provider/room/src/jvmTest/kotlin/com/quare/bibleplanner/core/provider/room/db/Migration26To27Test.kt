package com.quare.bibleplanner.core.provider.room.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class Migration26To27Test {
    private val chapterConversation = conversation(
        id = "chapter",
        dayNumber = null,
        updatedAt = 20L,
    )
    private val dayConversation = conversation(
        id = "day",
        dayNumber = 4,
        updatedAt = 10L,
    )
    private val stored = listOf(chapterConversation, dayConversation)

    private lateinit var migration: MigrationTestDatabase
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        migration = MigrationTestDatabase(
            version = 26,
            insertRows = { connection -> stored.forEach { connection.insertVersion26Conversation(it) } },
        )
        database = migration.database
    }

    @AfterTest
    fun tearDown() {
        migration.close()
    }

    @Test
    fun `GIVEN conversations of version 26 WHEN migrating THEN keeps each one and doesnt know its chapter`() = runTest {
        // When
        val conversations = database.chatDao().observeConversations().first()

        // Then
        assertEquals(
            expected = stored,
            actual = conversations,
        )
    }

    @Test
    fun `GIVEN conversations of version 26 WHEN a refresh brings the chapter of one THEN stores it`() = runTest {
        // Given
        val refreshed = chapterConversation.copy(
            chapterBookId = "GEN",
            chapterNumber = 40,
        )

        // When
        database.chatDao().upsertConversations(listOf(refreshed))

        // Then
        assertEquals(
            expected = listOf(refreshed, dayConversation),
            actual = database.chatDao().observeConversations().first(),
        )
    }

    private fun conversation(
        id: String,
        dayNumber: Int?,
        updatedAt: Long,
    ): ChatConversationEntity = ChatConversationEntity(
        id = id,
        title = "Conversation $id",
        preview = "A question",
        contextLabel = "Genesis 40",
        dayNumber = dayNumber,
        weekNumber = dayNumber?.let { 1 },
        readingPlanType = dayNumber?.let { "BOOKS" },
        chapterBookId = null,
        chapterNumber = null,
        updatedAtEpochMillis = updatedAt,
    )

    private fun SQLiteConnection.insertVersion26Conversation(conversation: ChatConversationEntity) {
        val readingPlanType = conversation.readingPlanType?.let { "'$it'" } ?: "NULL"
        execSQL(
            "INSERT INTO chat_conversations (id, title, preview, contextLabel, dayNumber, weekNumber, " +
                "readingPlanType, updatedAtEpochMillis) VALUES ('${conversation.id}', '${conversation.title}', " +
                "'${conversation.preview}', '${conversation.contextLabel}', ${conversation.dayNumber ?: "NULL"}, " +
                "${conversation.weekNumber ?: "NULL"}, $readingPlanType, ${conversation.updatedAtEpochMillis})",
        )
    }
}
