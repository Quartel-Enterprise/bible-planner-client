package com.quare.bibleplanner.android.navigation.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.toStackWithoutHiddenStudies

@Composable
internal fun rememberDisplayBackStack(
    isStudyPaneShown: Boolean,
    backStack: List<NavKey>,
    appBackStack: AppBackStack,
): List<NavKey> {
    // Why: saved because rotation recreates the activity and the new one must know the pane was there.
    var wasStudyPaneShown by rememberSaveable { mutableStateOf(isStudyPaneShown) }
    val isClosingStudyPane = !isStudyPaneShown && wasStudyPaneShown
    val topRoute = backStack.lastOrNull()
    LaunchedEffect(isStudyPaneShown, topRoute) {
        appBackStack.updateLayout(
            isStudyPaneShown = isStudyPaneShown,
            isClosingStudyPane = isClosingStudyPane,
        )
        wasStudyPaneShown = isStudyPaneShown
    }
    // Why: the frame before the effect runs already draws the stack without the study that lost its pane.
    return remember(isStudyPaneShown, isClosingStudyPane, backStack) {
        if (isStudyPaneShown) backStack else backStack.toStackWithoutHiddenStudies(isClosingStudyPane)
    }
}
