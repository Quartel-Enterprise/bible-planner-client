package com.quare.bibleplanner.feature.reportaicontent.presentation.factory

import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.core.utils.mail.EncodeMailtoComponent
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts

/*
 * Why: the message has the whole report, since whoever reached the daily limit already wrote it. Some email apps and
 * systems cut or refuse an address much over 2,000 characters, so the texts give way, the AI's first.
 */
internal class ReportMailtoFactory(
    private val loadTexts: LoadReportEmailTexts,
    private val encodeMailtoComponent: EncodeMailtoComponent,
) {
    suspend fun create(state: ReportAiContentUiState): String {
        val texts = loadTexts(state)
        val contentLabel = encodeMailtoComponent("\n\n${texts.contentLabel}:\n")
        val content = encodeMailtoComponent(state.content)
        val contentRoom = content.length.coerceAtMost(MAX_RESERVED_CONTENT_LENGTH)
        return buildString {
            appendBeginning(texts)
            val comment = state.comment.trim()
            if (comment.isNotEmpty()) {
                append(encodeMailtoComponent("\n${texts.commentLabel}: "))
                append(
                    encodeWithin(
                        text = comment,
                        maxLength = MAX_LENGTH - length - contentLabel.length - contentRoom,
                    ),
                )
            }
            append(contentLabel)
            append(
                encodeWithin(
                    text = state.content,
                    maxLength = MAX_LENGTH - length,
                    encodedText = content,
                ),
            )
        }
    }

    private fun StringBuilder.appendBeginning(texts: ReportEmailTexts) {
        append("mailto:${SupportContact.EMAIL}")
        append("?subject=${encodeMailtoComponent(texts.subject)}")
        append("&body=${encodeMailtoComponent("${texts.placeLabel}: ")}")
        append(
            encodeWithin(
                text = texts.place,
                maxLength = MAX_PLACE_LENGTH,
            ),
        )
        texts.reason?.let { reason -> append(encodeMailtoComponent("\n${texts.reasonLabel}: $reason")) }
    }

    // Why: by whole characters, since half of an encoded one makes the address invalid.
    private fun encodeWithin(
        text: String,
        maxLength: Int,
        encodedText: String = encodeMailtoComponent(text),
    ): String {
        if (encodedText.length <= maxLength) return encodedText
        val ellipsis = encodeMailtoComponent(ELLIPSIS)
        if (ellipsis.length > maxLength) return ""
        return buildString {
            var index = 0
            while (index < text.length) {
                val isPair = text[index].isHighSurrogate() && text.getOrNull(index + 1)?.isLowSurrogate() == true
                val end = index + if (isPair) 2 else 1
                val character = encodeMailtoComponent(text.substring(index, end))
                if (length + character.length + ellipsis.length > maxLength) break
                append(character)
                index = end
            }
            append(ellipsis)
        }
    }

    private companion object {
        const val MAX_LENGTH = 2_000
        const val MAX_PLACE_LENGTH = 300
        const val MAX_RESERVED_CONTENT_LENGTH = 200
        const val ELLIPSIS = "…"
    }
}
