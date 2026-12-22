package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.core.model.book.ChapterRef

// Why: by place and not by the note's id, since the first stroke beside a verse is made before its note exists.
internal data class NoteMarginSlot(
    val chapter: ChapterRef,
    val verseNumber: Int,
    val noteIndex: Int,
)
