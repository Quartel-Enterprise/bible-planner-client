package com.quare.bibleplanner.feature.books.presentation.model

// Why: id is whatever the platform's audio API calls the input, so it only means something on the device that sent it.
data class BookMicrophone(
    val id: String,
    val name: String,
)
