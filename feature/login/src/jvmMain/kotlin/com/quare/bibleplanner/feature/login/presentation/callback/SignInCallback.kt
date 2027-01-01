package com.quare.bibleplanner.feature.login.presentation.callback

// Why: the browser waits for respond, so its page can say how the sign-in ended and not only that it came back.
internal class SignInCallback(
    val answer: Answer,
    val respond: suspend (html: String) -> Unit,
) {
    sealed interface Answer {
        data class Code(
            val value: String,
        ) : Answer

        data object Canceled : Answer

        data class Refused(
            val message: String,
        ) : Answer
    }
}
