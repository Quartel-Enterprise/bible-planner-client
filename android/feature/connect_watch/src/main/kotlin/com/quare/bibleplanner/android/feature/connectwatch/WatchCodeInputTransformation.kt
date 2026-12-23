package com.quare.bibleplanner.android.feature.connectwatch

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.placeCursorAtEnd
import com.quare.bibleplanner.feature.connectwatch.presentation.model.toWatchCode

/*
 * Why: the ViewModel cleans the code too, but the field draws what is typed before the ViewModel answers, so a letter
 * in lowercase or a seventh one would flash in the cells.
 */
internal object WatchCodeInputTransformation : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val typed = asCharSequence().toString()
        val code = typed.toWatchCode(previousCode = originalText.toString())
        if (code != typed) {
            replace(
                start = 0,
                end = length,
                text = code,
            )
            placeCursorAtEnd()
        }
    }
}
