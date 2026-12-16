package com.quare.bibleplanner.core.books.presentation.model

data class BookMicrophonePickerModel(
    val microphones: List<BookMicrophone>,
    val selectedId: String,
)
