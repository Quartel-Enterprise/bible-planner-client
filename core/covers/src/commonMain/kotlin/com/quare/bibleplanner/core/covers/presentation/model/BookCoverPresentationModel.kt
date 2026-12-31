package com.quare.bibleplanner.core.covers.presentation.model

/*
 * Why: what a book's cover shows, on the list of books and on the book's page. readShare, from 0 to 1, is how much of it
 * is colored, from the bottom. isFinaleVisible is only true once the finale was seen on the book's page or in its sheet:
 * until then no screen must give it away.
 */
data class BookCoverPresentationModel(
    val readShare: Float,
    val isCheckVisible: Boolean,
    val isFinaleVisible: Boolean,
)
