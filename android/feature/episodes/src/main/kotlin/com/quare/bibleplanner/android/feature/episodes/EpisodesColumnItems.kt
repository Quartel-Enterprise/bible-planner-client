package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.list.columnRowTraversal
import com.quare.bibleplanner.android.designsystem.list.createColumnPlacements
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape

internal const val FOLD_COLUMN_COUNT = 2
private val columnSpacing = 12.dp

/*
 * Why: across a hinge the rows fill two columns, read like the Books list. The two rows of a line share one item, so
 * the shorter one grows to the other's height and both columns keep the same gaps. That item has the keys of both, so
 * the list finds a row again when the layout changes.
 */
internal fun <T> LazyListScope.columnRows(
    rows: List<T>,
    foldColumns: FoldListColumns?,
    sectionIndex: Int,
    key: (T) -> String,
    rowContent: @Composable (row: T, shape: Shape, modifier: Modifier) -> Unit,
) {
    if (foldColumns == null) {
        itemsIndexed(
            items = rows,
            key = { _, row -> key(row) },
        ) { index, row ->
            rowContent(
                row,
                createSegmentedListItemShape(
                    index = index,
                    count = rows.size,
                ),
                Modifier.columnRowTraversal(
                    sectionIndex = sectionIndex,
                    readingIndex = index,
                ),
            )
        }
        return
    }
    val lines = createColumnPlacements(
        items = rows,
        columnCount = FOLD_COLUMN_COUNT,
    ).chunked(FOLD_COLUMN_COUNT)
    items(
        count = lines.size,
        key = { index -> lines[index].mapTo(ArrayList()) { placement -> key(placement.item) } },
    ) { index ->
        val line = lines[index]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = foldColumns.toArrangement(),
        ) {
            line.forEach { placement ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .columnRowTraversal(
                            sectionIndex = sectionIndex,
                            readingIndex = placement.readingIndex,
                        ),
                ) {
                    rowContent(
                        placement.item,
                        createSegmentedListItemShape(
                            index = placement.indexInColumn,
                            count = placement.columnSize,
                        ),
                        Modifier.fillMaxHeight(),
                    )
                }
            }
            if (line.size < FOLD_COLUMN_COUNT) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

// Why: a card or a message alone on its line stays on the first half, instead of lying across the hinge.
internal fun LazyListScope.firstColumnItem(
    key: String,
    foldColumns: FoldListColumns?,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        if (foldColumns == null) {
            content()
        } else {
            Row(horizontalArrangement = foldColumns.toArrangement()) {
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

// Why: the middle gap is never narrower than a hinge that takes room.
internal fun FoldListColumns.toArrangement(): Arrangement.Horizontal = Arrangement.spacedBy(maxOf(columnSpacing, gap))
