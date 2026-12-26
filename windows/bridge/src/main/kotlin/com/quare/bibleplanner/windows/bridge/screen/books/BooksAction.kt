package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface BooksAction {
    @Serializable
    @SerialName("scrollToTop")
    data object ScrollToTop : BooksAction
}
