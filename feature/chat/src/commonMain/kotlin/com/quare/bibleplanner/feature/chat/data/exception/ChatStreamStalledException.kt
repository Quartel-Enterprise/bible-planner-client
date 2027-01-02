package com.quare.bibleplanner.feature.chat.data.exception

internal class ChatStreamStalledException(
    cause: Throwable,
) : Exception("Chat stream stalled", cause)
