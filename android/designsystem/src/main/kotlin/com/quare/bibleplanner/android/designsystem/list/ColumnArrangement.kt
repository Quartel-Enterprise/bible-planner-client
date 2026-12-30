package com.quare.bibleplanner.android.designsystem.list

/*
 * Why: on a wide screen a list has two columns, so its rows don't stretch, and it reads down the first column and
 * then down the second, like a printed index. The rows are laid out line by line, so the items come out interleaved:
 * each line holds the next item of every column. The first columns take the items left over, so no column is more
 * than one item shorter than another.
 */
fun <T> createColumnPlacements(
    items: List<T>,
    columnCount: Int,
): List<ColumnPlacement<T>> {
    val usedColumnCount = columnCount.coerceAtLeast(1)
    val shortColumnSize = items.size / usedColumnCount
    val longColumnCount = items.size % usedColumnCount
    val columnSizes = List(usedColumnCount) { column -> shortColumnSize + if (column < longColumnCount) 1 else 0 }
    val columnStarts = columnSizes.runningFold(0, Int::plus)
    return (0 until columnSizes.max()).flatMap { rowIndex ->
        columnSizes.indices.filter { column -> rowIndex < columnSizes[column] }.map { column ->
            val readingIndex = columnStarts[column] + rowIndex
            ColumnPlacement(
                item = items[readingIndex],
                readingIndex = readingIndex,
                indexInColumn = rowIndex,
                columnSize = columnSizes[column],
            )
        }
    }
}
