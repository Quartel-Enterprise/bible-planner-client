package com.quare.bibleplanner.android.designsystem.list

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

private const val ROW_HEIGHT = 100

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "w400dp-h400dp-mdpi",
)
internal class KeepListPlaceEffectTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private var layout by mutableStateOf(SPLIT)
    private lateinit var listState: LazyListState

    @Test
    fun `GIVEN a list at its top WHEN the layout gains items above THEN it stays at its top`() {
        // Given
        showList(initialLayout = SPLIT)

        // When
        changeLayout(SINGLE)

        // Then
        assertPosition(
            index = 0,
            offset = 0,
        )
    }

    @Test
    fun `GIVEN a scrolled list WHEN the layout gains items above THEN the same row stays first`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 5,
            offset = 30,
        )

        // When
        changeLayout(SINGLE)

        // Then
        assertPosition(
            index = 7,
            offset = 30,
        )
    }

    @Test
    fun `GIVEN a place only one layout has WHEN going through another and back THEN it is kept`() {
        // Given
        showList(initialLayout = SINGLE)
        scrollTo(
            index = 1,
            offset = 40,
        )

        // When
        changeLayout(SPLIT)
        val splitPosition = getPosition()
        changeLayout(SINGLE)

        // Then
        assertEquals(
            ListPosition(
                index = 0,
                offset = 0,
            ),
            splitPosition,
        )
        assertPosition(
            index = 1,
            offset = 40,
        )
    }

    @Test
    fun `GIVEN a list scrolled after a layout change WHEN going back THEN the new place is the one kept`() {
        // Given
        showList(initialLayout = SINGLE)
        scrollTo(
            index = 1,
            offset = 40,
        )
        changeLayout(SPLIT)

        // When
        scrollTo(
            index = 6,
            offset = 0,
        )
        changeLayout(SINGLE)

        // Then
        assertPosition(
            index = 8,
            offset = 0,
        )
    }

    @Test
    fun `GIVEN a layout without the list in between WHEN the list returns THEN its place is kept`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 5,
            offset = 30,
        )

        // When
        changeLayout(NO_LIST)
        changeLayout(SINGLE)

        // Then
        assertPosition(
            index = 7,
            offset = 30,
        )
    }

    @Test
    fun `GIVEN a row that goes to the second column WHEN two rows share a line THEN its line is first`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 11,
            offset = 0,
        )

        // When
        changeLayout(PAIRS)

        // Then
        assertPosition(
            index = 5,
            offset = 0,
        )
    }

    @Test
    fun `GIVEN a scrolled section WHEN the sections become one item THEN it scrolls to the section`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 5,
            offset = 30,
        )

        // When
        changeLayout(COLUMNS)

        // Then
        assertPosition(
            index = 0,
            offset = 5 * ROW_HEIGHT + 30,
        )
    }

    @Test
    fun `GIVEN one item of sections scrolled WHEN they become items THEN the section is first`() {
        // Given
        showList(initialLayout = COLUMNS)
        scrollTo(
            index = 0,
            offset = 5 * ROW_HEIGHT + 30,
        )

        // When
        changeLayout(SPLIT)

        // Then
        assertPosition(
            index = 5,
            offset = 30,
        )
    }

    @Test
    fun `GIVEN a scrolled list WHEN it is restored in another layout THEN the same row stays first`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 5,
            offset = 30,
        )

        // When
        layoutOnRestore = SINGLE
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        // Then
        assertPosition(
            index = 7,
            offset = 30,
        )
    }

    @Test
    fun `GIVEN a kept place WHEN a search puts another row there THEN the next layout shows that row`() {
        // Given
        showList(initialLayout = SINGLE)
        scrollTo(
            index = 1,
            offset = 0,
        )
        changeLayout(SPLIT)
        rowPrefix = "found"
        compose.waitForIdle()
        scrollTo(
            index = 0,
            offset = 0,
        )

        // When
        changeLayout(SINGLE)

        // Then
        assertPosition(
            index = 0,
            offset = 0,
        )
    }

    @Test
    fun `GIVEN a scrolled list WHEN an item is picked as the layout changes THEN the list goes to it`() {
        // Given
        showList(initialLayout = COLUMNS)
        scrollTo(
            index = 0,
            offset = 2 * ROW_HEIGHT,
        )

        // When
        pickedKey = "row-8"
        changeLayout(SPLIT)

        // Then
        assertPosition(
            index = 8,
            offset = 0,
        )
    }

    @Test
    fun `GIVEN a scrolled list WHEN an item is picked in the same layout THEN the list stays where it is`() {
        // Given
        showList(initialLayout = SPLIT)
        scrollTo(
            index = 5,
            offset = 30,
        )

        // When
        pickedKey = "row-8"
        compose.waitForIdle()

        // Then
        assertPosition(
            index = 5,
            offset = 30,
        )
    }

    @Test
    fun `GIVEN a picked item WHEN it is let go and the layout changes back THEN the list stays at it`() {
        // Given
        showList(initialLayout = COLUMNS)
        pickedKey = "row-8"
        changeLayout(SPLIT)

        // When
        pickedKey = null
        changeLayout(COLUMNS)

        // Then
        assertPosition(
            index = 0,
            offset = 8 * ROW_HEIGHT,
        )
    }

    private var rowPrefix by mutableStateOf("row")
    private var pickedKey by mutableStateOf<String?>(null)
    private var layoutOnRestore: String? = null

    private fun showList(initialLayout: String) {
        layout = initialLayout
        restoration.setContent {
            val shownLayout = remember { layoutOnRestore } ?: layout
            val state = rememberLazyListState()
            listState = state
            val sectionTops = remember { ListSectionTops() }
            val keeper = rememberListPlaceKeeper(
                listState = state,
                sectionTops = sectionTops.takeIf { usesSections },
            )
            if (shownLayout != NO_LIST) {
                val content = createContent(
                    layout = shownLayout,
                    sectionTops = sectionTops,
                )
                KeepListPlaceEffect(
                    layoutName = shownLayout,
                    keeper = keeper,
                    listState = state,
                    sectionTops = sectionTops.takeIf { usesSections },
                    pickedKey = pickedKey,
                    content = content,
                )
                LazyColumn(
                    modifier = Modifier.size(300.dp),
                    state = state,
                    content = content,
                )
            }
        }
        compose.waitForIdle()
    }

    // Why: a list whose lines hold two rows has no sections to look for inside them.
    private val usesSections: Boolean
        get() = layout != PAIRS

    private fun createContent(
        layout: String,
        sectionTops: ListSectionTops,
    ): LazyListScope.() -> Unit = {
        when (layout) {
            COLUMNS -> item(key = List(20) { index -> "row-$index" }.toCollection(ArrayList())) {
                Column {
                    repeat(20) { index ->
                        RowBox(
                            modifier = sectionTops.track(
                                key = "row-$index",
                                isLeading = true,
                            ),
                        )
                    }
                }
            }

            PAIRS -> items(
                count = 10,
                key = { line -> arrayListOf("row-${line * 2}", "row-${line * 2 + 1}") },
            ) {
                RowBox()
            }

            else -> {
                if (layout == SINGLE) {
                    item(key = "hero") { RowBox() }
                    item(key = "progress") { RowBox() }
                }
                items(
                    count = 20,
                    key = { index -> "$rowPrefix-$index" },
                ) {
                    RowBox()
                }
            }
        }
    }

    private fun changeLayout(newLayout: String) {
        layout = newLayout
        compose.waitForIdle()
    }

    private fun scrollTo(
        index: Int,
        offset: Int,
    ) {
        compose.runOnIdle {
            runBlocking {
                listState.scrollToItem(
                    index = index,
                    scrollOffset = offset,
                )
            }
        }
        compose.waitForIdle()
    }

    private fun getPosition(): ListPosition = ListPosition(
        index = listState.firstVisibleItemIndex,
        offset = listState.firstVisibleItemScrollOffset,
    )

    private fun assertPosition(
        index: Int,
        offset: Int,
    ) {
        assertEquals(
            ListPosition(
                index = index,
                offset = offset,
            ),
            getPosition(),
        )
    }

    private companion object {
        private const val SINGLE = "single"
        private const val SPLIT = "split"
        private const val COLUMNS = "columns"
        private const val PAIRS = "pairs"
        private const val NO_LIST = "no_list"
    }
}

@Composable
private fun RowBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT.dp),
    )
}
