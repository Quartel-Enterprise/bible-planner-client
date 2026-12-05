package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickText

/** Opens Genesis from the Books tab of a fresh install, where no chapter is read yet, and then one of its chapters. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.openGenesisChapterFromTheBooksTab(chapter: Int) {
    clickText("Books")
    clickText("Genesis")
    awaitNode(bookReadCount(readChapters = 0))
    openChapterOfTheOpenBook(chapter)
}

/** Opens a chapter from the chapter grid of the Genesis screen already on screen. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.openChapterOfTheOpenBook(chapter: Int) {
    click(hasText("$chapter") and hasClickAction())
    awaitText("WEB Gn $chapter:1")
}
