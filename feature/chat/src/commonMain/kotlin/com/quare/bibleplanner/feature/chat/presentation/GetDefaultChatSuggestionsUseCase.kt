package com.quare.bibleplanner.feature.chat.presentation

import bibleplanner.feature.chat.generated.strings.BundledStrings
import com.quare.bibleplanner.core.utils.locale.BundledString

internal class GetDefaultChatSuggestionsUseCase : GetDefaultChatSuggestions {
    private val readingSuggestions: List<BundledString> = listOf(
        BundledStrings.chat_default_suggestion_summary,
        BundledStrings.chat_default_suggestion_context,
        BundledStrings.chat_default_suggestion_application,
    )
    private val openSuggestions: List<BundledString> = listOf(
        BundledStrings.chat_default_suggestion_start,
        BundledStrings.chat_default_suggestion_plan,
        BundledStrings.chat_default_suggestion_grace,
    )

    override suspend fun invoke(hasReadingContext: Boolean): List<String> =
        (if (hasReadingContext) readingSuggestions else openSuggestions).map(BundledString::read)
}
