package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineGridRowModel

private val elementPadding = 20.dp
private val highlightBackground = Color.White.copy(alpha = 0.16f)

// Why: elements fade in and out with the timeline, so the stage never jumps from one to the next.
@Composable
internal fun StageElementsColumn(
    elements: List<ActiveElementModel>,
    onReferenceClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: a plain holder keeps the last elements drawn while they fade out, and writing it doesn't recompose.
    val shown = remember { ShownElements() }
    if (elements.isNotEmpty()) shown.elements = elements
    AnimatedVisibility(
        visible = elements.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(elementPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            shown.elements.forEach { active ->
                StageElementContent(
                    active = active,
                    onReferenceClick = onReferenceClick,
                )
            }
        }
    }
}

private class ShownElements {
    var elements: List<ActiveElementModel> = emptyList()
}

@Composable
private fun StageElementContent(
    active: ActiveElementModel,
    onReferenceClick: (String) -> Unit,
) {
    when (val element = active.element) {
        is TimelineElementModel.Title -> TitleElementContent(
            element = element,
            onReferenceClick = onReferenceClick,
        )

        is TimelineElementModel.Quote -> QuoteElementContent(
            element = element,
            onReferenceClick = onReferenceClick,
        )

        is TimelineElementModel.Grid -> GridElementContent(
            rows = element.rows.take(active.visibleParts),
            highlightedColumns = active.highlightedColumns,
        )

        is TimelineElementModel.ItemList -> ListElementContent(
            element = element,
            visibleCount = active.visibleParts,
        )

        is TimelineElementModel.EndCard -> EndCardElementContent(element = element)
    }
}

@Composable
private fun TitleElementContent(
    element: TimelineElementModel.Title,
    onReferenceClick: (String) -> Unit,
) {
    element.kicker?.let { kicker ->
        Text(
            text = kicker.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = stageAccent,
        )
    }
    Text(
        text = element.title,
        style = MaterialTheme.typography.headlineMedium,
        fontFamily = displaySerifFontFamily,
        color = onStage,
        textAlign = TextAlign.Center,
    )
    element.reference?.let { reference ->
        ReferenceButton(
            reference = reference,
            onClick = onReferenceClick,
        )
    }
}

@Composable
private fun QuoteElementContent(
    element: TimelineElementModel.Quote,
    onReferenceClick: (String) -> Unit,
) {
    Text(
        text = stringResource(
            R.string.episode_player_quote,
            element.text,
        ),
        style = MaterialTheme.typography.titleLarge,
        fontFamily = displaySerifFontFamily,
        fontStyle = FontStyle.Italic,
        color = onStage,
        textAlign = TextAlign.Center,
    )
    element.reference?.let { reference ->
        ReferenceButton(
            reference = reference,
            onClick = onReferenceClick,
        )
    }
}

// Why: a reference opens the reader in the person's own version, which the label says for screen readers.
@Composable
private fun ReferenceButton(
    reference: String,
    onClick: (String) -> Unit,
) {
    val description = stringResource(
        R.string.episode_player_open_reference,
        reference,
    )
    TextButton(
        modifier = Modifier.semantics { contentDescription = description },
        onClick = { onClick(reference) },
    ) {
        Text(
            text = reference,
            style = MaterialTheme.typography.labelLarge,
            color = stageAccent,
        )
    }
}

@Composable
private fun GridElementContent(
    rows: List<TimelineGridRowModel>,
    highlightedColumns: Set<Int>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.label?.let { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(0.6f),
                        style = MaterialTheme.typography.labelMedium,
                        color = onStageMuted,
                    )
                }
                row.cells.forEachIndexed { column, cell ->
                    val background = if (column in highlightedColumns) highlightBackground else Color.Transparent
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = background,
                                shape = RoundedCornerShape(8.dp),
                            ).padding(6.dp),
                    ) {
                        cell.kicker?.let { kicker ->
                            Text(
                                text = kicker,
                                style = MaterialTheme.typography.labelSmall,
                                color = stageAccent,
                            )
                        }
                        Text(
                            text = cell.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = onStage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListElementContent(
    element: TimelineElementModel.ItemList,
    visibleCount: Int,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        element.heading?.let { heading ->
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = displaySerifFontFamily,
                color = onStage,
            )
        }
        element.items.take(visibleCount).forEach { item ->
            Column {
                Text(
                    text = stringResource(
                        R.string.episode_player_list_item,
                        item.text,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = onStage,
                )
                item.caption?.let { caption ->
                    Text(
                        text = caption,
                        modifier = Modifier.padding(start = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = onStageMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun EndCardElementContent(element: TimelineElementModel.EndCard) {
    Text(
        text = element.title,
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = displaySerifFontFamily,
        color = onStage,
        textAlign = TextAlign.Center,
    )
    element.subtitle?.let { subtitle ->
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = onStageMuted,
            textAlign = TextAlign.Center,
        )
    }
}
