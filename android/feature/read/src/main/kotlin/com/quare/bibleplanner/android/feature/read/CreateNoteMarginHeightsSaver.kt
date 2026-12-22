package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.saveable.Saver

// Why: a restored value skips rememberSaveable's inputs, so the layout the heights are from is saved with them.
internal fun createNoteMarginHeightsSaver(layoutKey: String): Saver<NoteMarginHeights, Map<String, Map<String, Int>>> =
    Saver(
        save = { noteMarginHeights -> mapOf(layoutKey to noteMarginHeights.toMap()) },
        restore = { heightsByLayout -> heightsByLayout[layoutKey]?.let(::NoteMarginHeights) },
    )
