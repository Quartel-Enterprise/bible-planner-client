package com.quare.bibleplanner.core.episodes.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals

internal class QuotationMarksTest {
    @Test
    fun `GIVEN a text between quotation marks WHEN removing them THEN gives the text alone`() {
        // Given
        val texts = listOf(
            "“Let us make man in our image.”",
            "«Let us make man in our image.»",
            "\"Let us make man in our image.\"",
            "‘Let us make man in our image.’",
            " “Let us make man in our image.” ",
            "“Let us make man in our image”.",
        )

        // When
        val results = texts.map(String::toUnquotedText)

        // Then
        assertEquals(List(texts.size) { "Let us make man in our image." }, results)
    }

    @Test
    fun `GIVEN a text whose marks do not surround it WHEN removing them THEN gives it as it is`() {
        // Given
        val texts = listOf(
            "In the beginning",
            "God said, “Let there be light.”",
            "“Where are you?” he asked. “I heard you.”",
            "\"Yes\", he said, \"no\"",
            "‘God’s image’",
            "“Unclosed",
            "“",
            "",
        )

        // When
        val results = texts.map(String::toUnquotedText)

        // Then
        assertEquals(texts, results)
    }

    @Test
    fun `GIVEN a quote inside the quote WHEN removing its marks THEN keeps the inner ones`() {
        // Given
        val text = "“God said, ‘Let there be light.’”"

        // When
        val result = text.toUnquotedText()

        // Then
        assertEquals("God said, ‘Let there be light.’", result)
    }
}
