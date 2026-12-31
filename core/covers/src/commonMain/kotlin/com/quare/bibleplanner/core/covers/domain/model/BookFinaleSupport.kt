package com.quare.bibleplanner.core.covers.domain.model

/*
 * Why: whether this app draws the finale, in its sheet and on the book's page. Each platform says it in its
 * platformCoversModule. Until it does, nothing opens the sheet nor waits for a finale to end, and the finales stay unseen.
 */
data class BookFinaleSupport(
    val isDrawn: Boolean,
)
