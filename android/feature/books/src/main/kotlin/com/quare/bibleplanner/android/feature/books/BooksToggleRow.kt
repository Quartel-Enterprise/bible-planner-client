package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.search.ListDropdownMenu
import com.quare.bibleplanner.android.designsystem.search.ListMenuOption
import com.quare.bibleplanner.core.books.presentation.model.readTestamentTitle
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

// Why: four options sit beside the testament filter, so each is a little narrower than it is tall.
private val layoutOptionWidth = 42.dp
private val layoutOptionHeight = 48.dp
private val layoutIconSize = 18.dp

@Composable
internal fun BooksToggleRow(
    selectedTestamentFilter: BookTestamentFilter,
    isTestamentMenuVisible: Boolean,
    selectedLayoutFormat: BookLayoutFormat,
    isWide: Boolean,
    onEvent: (BooksUiEvent) -> Unit,
) {
    // Why: on a narrow phone a long testament name and the four options don't share a line, so the options wrap under it.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        TestamentFilterChip(
            selectedTestamentFilter = selectedTestamentFilter,
            isMenuVisible = isTestamentMenuVisible,
            onEvent = onEvent,
        )
        LayoutFormatToggle(
            selectedLayoutFormat = selectedLayoutFormat,
            isWide = isWide,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun TestamentFilterChip(
    selectedTestamentFilter: BookTestamentFilter,
    isMenuVisible: Boolean,
    onEvent: (BooksUiEvent) -> Unit,
) {
    Box {
        Surface(
            modifier = Modifier.semantics { role = Role.DropdownList },
            onClick = { onEvent(BooksUiEvent.OnToggleTestamentMenu) },
            shape = RoundedCornerShape(8.dp),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
            ),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = 8.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    modifier = Modifier.weight(
                        weight = 1f,
                        fill = false,
                    ),
                    text = testamentFilterLabel(selectedTestamentFilter),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = if (isMenuVisible) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ListDropdownMenu(
            isExpanded = isMenuVisible,
            onDismissRequest = { onEvent(BooksUiEvent.OnDismissTestamentMenu) },
            options = BookTestamentFilter.entries.map { testamentFilter ->
                ListMenuOption(
                    title = testamentFilterLabel(testamentFilter),
                    icon = testamentFilter.toIcon(),
                    isSelected = testamentFilter == selectedTestamentFilter,
                    onClick = { onEvent(BooksUiEvent.OnTestamentSelect(testamentFilter)) },
                )
            },
        )
    }
}

private fun BookTestamentFilter.toIcon(): ImageVector = when (this) {
    BookTestamentFilter.All -> Icons.AutoMirrored.Filled.LibraryBooks
    BookTestamentFilter.OldTestament -> Icons.Default.HistoryEdu
    BookTestamentFilter.NewTestament -> Icons.Default.AutoStories
}

@Composable
private fun testamentFilterLabel(testamentFilter: BookTestamentFilter): String {
    val testament = testamentFilter.testament ?: return stringResource(R.string.books_all_testaments)
    return testament.readTestamentTitle()
}

@Composable
private fun LayoutFormatToggle(
    selectedLayoutFormat: BookLayoutFormat,
    isWide: Boolean,
    onEvent: (BooksUiEvent) -> Unit,
) {
    val hasFixedColumns = !isWide && !isLargeBooksFont(LocalDensity.current.fontScale)
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = CircleShape,
            ).padding(2.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BookLayoutFormat.entries.forEach { format ->
            LayoutFormatOption(
                format = format,
                label = format.toLabel(hasFixedColumns),
                isSelected = selectedLayoutFormat == format,
                onClick = {
                    if (format != selectedLayoutFormat) onEvent(BooksUiEvent.OnLayoutFormatSelect(format))
                },
            )
        }
    }
}

@Composable
private fun LayoutFormatOption(
    format: BookLayoutFormat,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(
                width = layoutOptionWidth,
                height = layoutOptionHeight,
            ).clip(CircleShape)
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = format.toPainter(),
            contentDescription = label,
            tint = if (isSelected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(layoutIconSize),
        )
    }
}

@Composable
private fun BookLayoutFormat.toPainter(): Painter = when (this) {
    BookLayoutFormat.List -> rememberVectorPainter(Icons.AutoMirrored.Filled.List)
    BookLayoutFormat.Grid -> painterResource(R.drawable.ic_books_grid_spacious)
    BookLayoutFormat.GridMedium -> painterResource(R.drawable.ic_books_grid_medium)
    BookLayoutFormat.GridDense -> painterResource(R.drawable.ic_books_grid_dense)
}

/*
 * Why: a phone's columns are fixed, so its options name them; a wider screen or a large font changes the count, so
 * there they name the density.
 */
@Composable
private fun BookLayoutFormat.toLabel(hasFixedColumns: Boolean): String = when (this) {
    BookLayoutFormat.List -> stringResource(R.string.books_layout_list)

    BookLayoutFormat.Grid,
    BookLayoutFormat.GridMedium,
    BookLayoutFormat.GridDense,
    -> if (hasFixedColumns) {
        stringResource(
            R.string.books_layout_grid_columns,
            getBooksColumnCount(
                layoutFormat = this,
                isWide = false,
                foldColumns = null,
                contentWidth = 0.dp,
                gridSpacing = 0.dp,
                fontScale = 1f,
            ),
        )
    } else {
        stringResource(toDensityLabelRes())
    }
}

private fun BookLayoutFormat.toDensityLabelRes(): Int = when (this) {
    BookLayoutFormat.List -> R.string.books_layout_list
    BookLayoutFormat.Grid -> R.string.books_layout_grid_spacious
    BookLayoutFormat.GridMedium -> R.string.books_layout_grid_medium
    BookLayoutFormat.GridDense -> R.string.books_layout_grid_dense
}
