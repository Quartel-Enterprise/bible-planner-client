package com.quare.bibleplanner.feature.books.presentation.model

data class BookMicrophonePickerModel(
    val microphones: List<BookMicrophone>,
    val selectedId: String,
)
