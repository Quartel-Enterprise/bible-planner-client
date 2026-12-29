package com.quare.bibleplanner.feature.reportaicontent.presentation.factory

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ReportMailtoFactoryTest {
    private lateinit var factory: ReportMailtoFactory

    @Test
    fun `GIVEN a short report WHEN creating the address THEN holds all of it`() = runTest {
        // Given
        prepareScenario()
        val state = state(
            content = "God rested on day 6.\nThen & there?",
            comment = "It was day 7 = Sábado 🙏",
        )

        // When
        val mailto = factory.create(state)

        // Then
        val body = "Where: Assistant, Genesis 1\nReason: Wrong\nComment: It was day 7 = Sábado 🙏\n\n" +
            "What the AI wrote:\nGod rested on day 6.\nThen & there?"
        assertEquals(
            expected = "mailto:${SupportContact.EMAIL}?subject=AI%20report&body=${encode(body)}",
            actual = mailto,
        )
    }

    @Test
    fun `GIVEN no reason WHEN creating the address THEN leaves its line out`() = runTest {
        // Given
        prepareScenario(reason = null)
        val state = state(comment = "Not so")

        // When
        val mailto = factory.create(state)

        // Then
        assertEquals(
            expected = "Where: Assistant, Genesis 1\nComment: Not so\n\nWhat the AI wrote:\nThe text",
            actual = decodeBody(mailto),
        )
    }

    @Test
    fun `GIVEN a blank comment WHEN creating the address THEN leaves its line out`() = runTest {
        // Given
        prepareScenario()
        val state = state(comment = " \n ")

        // When
        val mailto = factory.create(state)

        // Then
        assertEquals(
            expected = "Where: Assistant, Genesis 1\nReason: Wrong\n\nWhat the AI wrote:\nThe text",
            actual = decodeBody(mailto),
        )
    }

    @Test
    fun `GIVEN a text that just fits WHEN creating the address THEN holds it whole`() = runTest {
        // Given
        prepareScenario()
        val content = "a".repeat(MAX_LENGTH - factory.create(state(content = "")).length)

        // When
        val mailto = factory.create(state(content = content))

        // Then
        assertEquals(
            expected = MAX_LENGTH,
            actual = mailto.length,
        )
        assertEquals(
            expected = content,
            actual = decodeContent(mailto),
        )
    }

    @Test
    fun `GIVEN a text one letter too long WHEN creating the address THEN cuts it with an ellipsis`() = runTest {
        // Given
        prepareScenario()
        val content = "a".repeat(MAX_LENGTH - factory.create(state(content = "")).length + 1)

        // When
        val mailto = factory.create(state(content = content))

        // Then
        assertCut(
            content = content,
            mailto = mailto,
        )
    }

    @Test
    fun `GIVEN a long text with accents WHEN creating the address THEN cuts it between characters`() = runTest {
        // Given
        prepareScenario()
        val contents = List(ENCODED_EMOJI_LENGTH) { offset -> "a".repeat(offset) + "ção é".repeat(1_000) }

        // When
        val mailtos = contents.map { content -> factory.create(state(content = content)) }

        // Then
        contents.zip(mailtos).forEach { (content, mailto) ->
            assertCut(
                content = content,
                mailto = mailto,
            )
        }
    }

    @Test
    fun `GIVEN a long text with emoji WHEN creating the address THEN never cuts one in half`() = runTest {
        // Given
        prepareScenario()
        val contents = List(ENCODED_EMOJI_LENGTH) { offset -> "a".repeat(offset) + "🙏".repeat(1_000) }

        // When
        val mailtos = contents.map { content -> factory.create(state(content = content)) }

        // Then
        contents.zip(mailtos).forEach { (content, mailto) ->
            assertCut(
                content = content,
                mailto = mailto,
            )
        }
    }

    @Test
    fun `GIVEN every text long WHEN creating the address THEN stays within the limit and keeps every line`() = runTest {
        // Given
        prepareScenario(place = "Gênesis 🙏 ".repeat(200))
        val state = state(
            content = "é🙏".repeat(5_000),
            comment = "ã🙏".repeat(333),
        )

        // When
        val mailto = factory.create(state)

        // Then
        assertTrue(mailto.length <= MAX_LENGTH, "The address has ${mailto.length} characters")
        val body = decodeBody(mailto)
        assertContains(body, "Where: Gênesis 🙏")
        assertContains(body, "\nReason: Wrong\n")
        assertContains(body, "\nComment: ã🙏")
        assertContains(body, "\n\nWhat the AI wrote:\né🙏")
    }

    @Test
    fun `GIVEN a long text and a comment WHEN creating the address THEN cuts only the text`() = runTest {
        // Given
        prepareScenario()
        val comment = "b".repeat(500)
        val content = "a".repeat(5_000)

        // When
        val mailto = factory.create(
            state(
                content = content,
                comment = comment,
            ),
        )

        // Then
        assertContains(decodeBody(mailto), "\nComment: $comment\n")
        assertCut(
            content = content,
            mailto = mailto,
        )
    }

    @Test
    fun `GIVEN the longest comment and a short text WHEN both fit THEN cuts neither`() = runTest {
        // Given
        prepareScenario()
        val comment = "b".repeat(1_000)

        // When
        val mailto = factory.create(state(comment = comment))

        // Then
        assertEquals(
            expected = "Where: Assistant, Genesis 1\nReason: Wrong\nComment: $comment\n\nWhat the AI wrote:\nThe text",
            actual = decodeBody(mailto),
        )
    }

    private fun assertCut(
        content: String,
        mailto: String,
    ) {
        assertTrue(mailto.length <= MAX_LENGTH, "The address has ${mailto.length} characters")
        // Why: cutting more than the next character and the ellipsis need would lose text for nothing.
        assertTrue(
            mailto.length > MAX_LENGTH - ENCODED_EMOJI_LENGTH,
            "The address has only ${mailto.length} characters",
        )
        val written = decodeContent(mailto)
        assertTrue(written.endsWith("…"), "No ellipsis at the end")
        assertTrue(content.startsWith(written.removeSuffix("…")), "The text changed: ${written.takeLast(5)}")
    }

    private fun decodeContent(mailto: String): String = decodeBody(mailto).substringAfter("What the AI wrote:\n")

    // Why: fails on a character cut in half, where URLDecoder would replace it.
    private fun decodeBody(mailto: String): String {
        val encoded = mailto.substringAfter("&body=")
        val bytes = ByteArrayOutputStream()
        var index = 0
        while (index < encoded.length) {
            if (encoded[index] == '%') {
                bytes.write(encoded.substring(index + 1, index + 3).toInt(radix = 16))
                index += 3
            } else {
                bytes.write(encoded[index].code)
                index++
            }
        }
        return Charsets.UTF_8
            .newDecoder()
            .decode(ByteBuffer.wrap(bytes.toByteArray()))
            .toString()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun state(
        content: String = "The text",
        comment: String = "",
    ): ReportAiContentUiState = ReportAiContentUiState(
        source = AiContentSource.CHAT,
        reference = "Genesis 1",
        content = content,
        selectedReason = null,
        comment = comment,
        isSending = false,
        failure = null,
    )

    private fun prepareScenario(
        place: String = "Assistant, Genesis 1",
        reason: String? = "Wrong",
    ) {
        factory = ReportMailtoFactory(
            loadTexts = {
                ReportEmailTexts(
                    subject = "AI report",
                    placeLabel = "Where",
                    place = place,
                    reasonLabel = "Reason",
                    reason = reason,
                    commentLabel = "Comment",
                    contentLabel = "What the AI wrote",
                )
            },
            encodeMailtoComponent = ::encode,
        )
    }

    private companion object {
        const val MAX_LENGTH = 2_000
        const val ENCODED_EMOJI_LENGTH = 12
    }
}
