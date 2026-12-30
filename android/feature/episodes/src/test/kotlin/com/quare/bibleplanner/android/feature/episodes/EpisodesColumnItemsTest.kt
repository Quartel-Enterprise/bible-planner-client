package com.quare.bibleplanner.android.feature.episodes

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.list.columnSectionTitleTraversal
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "w800dp-h800dp-mdpi",
)
internal class EpisodesColumnItemsTest {
    @get:Rule
    val compose = createComposeRule()

    private val rows = listOf("genesis", "exodus", "leviticus", "numbers", "deuteronomy")
    private val nextTitle = "historical_books"

    @Test
    fun `GIVEN one column WHEN read aloud THEN the rows keep their order before the next title`() {
        // Given
        val foldColumns: FoldListColumns? = null

        // When
        showRows(foldColumns)

        // Then
        assertEquals(rows + nextTitle, getReadingOrder())
    }

    @Test
    fun `GIVEN two columns across a hinge WHEN read aloud THEN the first column comes before the second`() {
        // Given
        val foldColumns = FoldListColumns(
            startPadding = 16.dp,
            endPadding = 16.dp,
            columnWidth = 384.dp,
            gap = 0.dp,
        )

        // When
        showRows(foldColumns)

        // Then
        assertEquals(rows + nextTitle, getReadingOrder())
    }

    private fun showRows(foldColumns: FoldListColumns?) {
        compose.setContent {
            LazyColumn {
                columnRows(
                    rows = rows,
                    foldColumns = foldColumns,
                    sectionIndex = 1,
                    key = { row -> row },
                ) { row, _, modifier ->
                    Box(modifier = modifier.testTag(row).size(50.dp))
                }
                item(key = nextTitle) {
                    Box(
                        modifier = Modifier
                            .columnSectionTitleTraversal(sectionIndex = 2)
                            .testTag(nextTitle)
                            .size(50.dp),
                    )
                }
            }
        }
    }

    // Why: what has no index of its own is read at 0, before everything that has one.
    private fun getReadingOrder(): List<String> = (listOf(nextTitle) + rows.reversed()).sortedBy { tag ->
        generateSequence(compose.onNodeWithTag(tag).fetchSemanticsNode(), SemanticsNode::parent)
            .firstNotNullOfOrNull { node -> node.config.getOrNull(SemanticsProperties.TraversalIndex) }
            ?: 0f
    }
}
