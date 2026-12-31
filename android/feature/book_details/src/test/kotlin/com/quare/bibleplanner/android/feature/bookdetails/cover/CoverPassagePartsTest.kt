package com.quare.bibleplanner.android.feature.bookdetails.cover

import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverPassagePartsTest {
    @Test
    fun `GIVEN one passage WHEN cutting the sentence THEN its link follows the words and names the book`() {
        // Given
        val references = listOf("1:1–2")

        // When
        val parts = createCoverPassageParts(
            markedSentence = "Inspired by $COVER_PASSAGE_MARK",
            bookName = "Ruth",
            references = references,
        )

        // Then
        assertEquals(
            expected = listOf(
                textPart("Inspired by"),
                linkPart(
                    text = "Ruth 1:1–2",
                    reference = "1:1–2",
                ),
            ),
            actual = parts,
        )
    }

    @Test
    fun `GIVEN three passages WHEN cutting the sentence THEN only the first link says the book`() {
        // Given
        val references = listOf("1:1", "2:2", "3:3")

        // When
        val parts = createCoverPassageParts(
            markedSentence = "Inspirada em $COVER_PASSAGE_MARK, $COVER_PASSAGE_MARK e $COVER_PASSAGE_MARK",
            bookName = "Rute",
            references = references,
        )

        // Then
        assertEquals(
            expected = listOf(
                textPart("Inspirada em"),
                linkPart(
                    text = "Rute 1:1",
                    reference = "1:1",
                    suffix = ",",
                ),
                linkPart(
                    text = "2:2",
                    reference = "2:2",
                ),
                textPart("e"),
                linkPart(
                    text = "3:3",
                    reference = "3:3",
                ),
            ),
            actual = parts,
        )
    }

    private fun textPart(text: String): CoverPassagePart = CoverPassagePart(
        text = text,
        suffix = "",
        reference = null,
    )

    private fun linkPart(
        text: String,
        reference: String,
        suffix: String = "",
    ): CoverPassagePart = CoverPassagePart(
        text = text,
        suffix = suffix,
        reference = reference,
    )
}
