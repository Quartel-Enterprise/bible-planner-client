package com.quare.bibleplanner.feature.books.presentation.model

/*
 * Why: what a book's cover shows. readShare, from 0 to 1, is how much of it is colored, from the bottom. isFinaleVisible
 * is only true once the finale was seen on the book's page or in its sheet: until then the list must not give it away.
 */
data class BookCoverPresentationModel(
    val readShare: Float,
    val isCheckVisible: Boolean,
    val isFinaleVisible: Boolean,
)
