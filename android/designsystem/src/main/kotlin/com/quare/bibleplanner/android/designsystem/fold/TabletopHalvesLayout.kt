package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.insets.asStable

/*
 * Why: standing half open, the half that stands is for reading and the half lying flat is for touching. What is read
 * takes the upright half and the controls the flat one, and nothing lies across the hinge. One layout for every
 * screen that splits this way. Only a screen that types in its controls (a search field) yields to the keyboard: one
 * whose controls fill their half would take the whole window while it shows.
 */
@Composable
fun TabletopHalvesLayout(
    fold: WindowFold,
    yieldsToKeyboard: Boolean,
    containerColor: Color = MaterialTheme.colorScheme.background,
    readingModifier: Modifier = Modifier,
    reading: @Composable () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    // Why: the keyboard takes most of the half lying flat, so the reading gives up its room and the controls stay whole.
    val isKeyboardShown = yieldsToKeyboard && WindowInsets.ime.getBottom(density) > 0
    // Why: CMP-10789 crashes on unattached insets when Nav3 moves a screen between scenes, as it does the studies.
    val readingInsets = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        .asStable()
    val controlsInsets = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        .asStable()
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = readingModifier
                    .fillMaxWidth()
                    .then(
                        if (isKeyboardShown) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.height(with(density) { fold.bounds.top.toDp() })
                        },
                    ).windowInsetsPadding(readingInsets),
                contentAlignment = Alignment.TopCenter,
            ) {
                reading()
            }
            Spacer(
                modifier = Modifier.height(
                    if (isKeyboardShown) 0.dp else with(density) { fold.bounds.height.toDp() },
                ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKeyboardShown) Modifier else Modifier.weight(1f))
                    .windowInsetsPadding(controlsInsets),
                content = controls,
            )
        }
    }
}
