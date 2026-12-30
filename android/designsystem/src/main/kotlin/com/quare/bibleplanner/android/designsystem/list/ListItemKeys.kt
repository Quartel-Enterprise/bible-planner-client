package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable

// Why: the keys come from the list's own content, so nothing repeats which items a layout shows and in what order.
internal fun collectListItemKeys(content: LazyListScope.() -> Unit): List<Any?> = ListItemKeyCollector()
    .apply(content)
    .keys

private class ListItemKeyCollector : LazyListScope {
    val keys = mutableListOf<Any?>()

    override fun item(
        key: Any?,
        contentType: Any?,
        content: @Composable LazyItemScope.() -> Unit,
    ) {
        keys += key
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        repeat(count) { index -> keys += key?.invoke(index) }
    }
}
