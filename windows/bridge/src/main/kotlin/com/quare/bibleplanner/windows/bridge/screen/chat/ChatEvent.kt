package com.quare.bibleplanner.windows.bridge.screen.chat

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ChatEvent {
    @Serializable
    @SerialName("changeInput")
    data class ChangeInput(
        val text: String,
    ) : ChatEvent

    // Why: with its text, so what was typed last is what is sent.
    @Serializable
    @SerialName("send")
    data class Send(
        val text: String,
    ) : ChatEvent

    @Serializable
    @SerialName("askSuggestion")
    data class AskSuggestion(
        val text: String,
    ) : ChatEvent

    @Serializable
    @SerialName("retry")
    data object Retry : ChatEvent

    @Serializable
    @SerialName("subscribe")
    data object Subscribe : ChatEvent

    // Why: the app opens and closes the list of conversations by itself, and only says it did.
    @Serializable
    @SerialName("openHistory")
    data object OpenHistory : ChatEvent

    @Serializable
    @SerialName("search")
    data class Search(
        val query: String,
    ) : ChatEvent

    @Serializable
    @SerialName("startConversation")
    data object StartConversation : ChatEvent

    @Serializable
    @SerialName("openConversation")
    data class OpenConversation(
        val id: String,
    ) : ChatEvent

    // Why: the app asks for the title and for the confirmation in its own dialogs, which the ViewModel takes as steps.
    @Serializable
    @SerialName("renameConversation")
    data class RenameConversation(
        val id: String,
        val title: String,
    ) : ChatEvent

    @Serializable
    @SerialName("deleteConversation")
    data class DeleteConversation(
        val id: String,
    ) : ChatEvent

    @Serializable
    @SerialName("back")
    data object Back : ChatEvent
}
