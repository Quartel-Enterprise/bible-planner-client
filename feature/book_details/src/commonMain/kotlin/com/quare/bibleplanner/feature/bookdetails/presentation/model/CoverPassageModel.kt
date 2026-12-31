package com.quare.bibleplanner.feature.bookdetails.presentation.model

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage

// Why: reference has no book name ("3:15–17"): the page already names the book, in the language it is drawn in.
data class CoverPassageModel(
    val reference: String,
    val passage: ScripturePassage,
)
