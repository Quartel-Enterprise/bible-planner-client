package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.ink.strokes.Stroke
import com.quare.bibleplanner.android.notedrawing.mapper.toInkStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.IdentityHashMap

/*
 * Why: building a stroke's shape is the costly part of drawing it, so each shared stroke keeps the one built for it, by
 * identity: comparing strokes by value would walk all their points. The stroke just drawn brings its own, which is
 * exactly what the finger left; rebuilt, it could shift by a hair as the finger lifts.
 */
@Stable
internal class InkStrokeCache(
    private val themeInkColor: Color,
) {
    private val inkStrokes = IdentityHashMap<NoteStroke, Stroke>()
    private var revision by mutableIntStateOf(0)

    fun getOrNull(noteStroke: NoteStroke): Stroke? {
        // Why: the map isn't observable, so reading the revision is what redraws the canvas when a shape arrives.
        revision
        return inkStrokes[noteStroke]
    }

    fun put(
        noteStroke: NoteStroke,
        inkStroke: Stroke,
    ) {
        inkStrokes[noteStroke] = inkStroke
        revision++
    }

    suspend fun load(noteStrokes: List<NoteStroke>) {
        val missingStrokes = noteStrokes.filterNot(inkStrokes::containsKey)
        if (missingStrokes.isEmpty()) return
        val loadedStrokes = withContext(Dispatchers.Default) {
            missingStrokes.map { noteStroke -> noteStroke to noteStroke.toInkStroke(themeInkColor) }
        }
        inkStrokes.putAll(loadedStrokes)
        revision++
    }
}

@Composable
internal fun rememberInkStrokeCache(
    noteDrawing: NoteDrawing?,
    themeInkColor: Color,
): InkStrokeCache {
    val cache = remember(themeInkColor) { InkStrokeCache(themeInkColor) }
    LaunchedEffect(cache, noteDrawing) {
        cache.load(noteDrawing?.strokes.orEmpty())
    }
    return cache
}
