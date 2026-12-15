package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.quare.bibleplanner.android.designsystem.sheet.SheetOrSidePanel
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSpeed
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import kotlin.math.roundToInt

private const val NORMAL_SPEED = 1f
private const val VALUE_FRACTION_DIGITS = 2
private const val PRESET_MIN_FRACTION_DIGITS = 1
private val popoverWidth = 380.dp
private val popoverTopOffset = 68.dp
private val popoverEndOffset = 16.dp
private val stepButtonSize = 52.dp
private val presetHeight = 44.dp
private val presetCaptionHeight = 16.dp

// Why: a sheet covers a phone's whole width, so a wide window gets the panel as a popover over the stage's corner.
@Composable
internal fun EpisodeSpeedPanel(
    state: EpisodePlayerUiState.Loaded,
    isPopover: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    if (isPopover) {
        SpeedPopoverSurface(onDismiss = onDismiss) {
            EpisodeSpeedControlsColumn(
                state = state,
                onEvent = onEvent,
            )
        }
    } else {
        SheetOrSidePanel(
            sheetCloseGuard = rememberSheetCloseGuard(),
            onDismiss = onDismiss,
        ) {
            // Why: the board draws the sheet without a title, so TalkBack gets the panel's name from its pane title.
            val title = stringResource(R.string.episode_player_speed)
            Column(
                modifier = Modifier
                    .semantics { paneTitle = title }
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 20.dp,
                    ),
            ) {
                EpisodeSpeedControlsColumn(
                    state = state,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun SpeedPopoverSurface(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val offset = with(density) {
        IntOffset(
            x = -popoverEndOffset.roundToPx(),
            y = popoverTopOffset.roundToPx(),
        )
    }
    Popup(
        alignment = Alignment.TopEnd,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = Modifier.width(popoverWidth),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = 20.dp,
                    end = 16.dp,
                    bottom = 12.dp,
                ),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun EpisodeSpeedControlsColumn(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val control = state.speedControl
    // Why: the drag shows its value live but the speed changes once, when the thumb is let go; kept until it arrives.
    var draggedSpeed by remember(state.speed) { mutableStateOf<Float?>(null) }
    val shownSpeed = draggedSpeed?.let(ListeningSpeed::normalize) ?: state.speed
    val valueText = speedNumberText(
        speed = shownSpeed,
        minFractionDigits = VALUE_FRACTION_DIGITS,
    )
    val sliderDescription = stringResource(R.string.episode_player_speed)
    val shownSpeedText = stringResource(R.string.episode_player_speed_value, valueText)
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            text = shownSpeedText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SpeedStepButton(
                isPlus = false,
                target = control.slower,
                onEvent = onEvent,
            )
            Slider(
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = sliderDescription
                        stateDescription = shownSpeedText
                    },
                value = shownSpeed,
                onValueChange = { speed -> draggedSpeed = speed },
                onValueChangeFinished = {
                    val speed = draggedSpeed?.let(ListeningSpeed::normalize)
                    if (speed == null || speed == state.speed) {
                        draggedSpeed = null
                    } else {
                        onEvent(
                            EpisodePlayerUiEvent.OnSpeedChange(
                                speed = speed,
                                source = EpisodeSpeedChangeSource.SLIDER,
                            ),
                        )
                    }
                },
                valueRange = control.min..control.max,
                steps = ((control.max - control.min) / control.step).roundToInt() - 1,
            )
            SpeedStepButton(
                isPlus = true,
                target = control.faster,
                onEvent = onEvent,
            )
        }
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            control.presets.forEach { preset ->
                SpeedPresetPill(
                    modifier = Modifier.weight(1f),
                    preset = preset,
                    isSelected = preset == shownSpeed,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun SpeedStepButton(
    isPlus: Boolean,
    target: Float?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    FilledTonalIconButton(
        modifier = Modifier.size(stepButtonSize),
        enabled = target != null,
        onClick = {
            target?.let { speed ->
                onEvent(
                    EpisodePlayerUiEvent.OnSpeedChange(
                        speed = speed,
                        source = EpisodeSpeedChangeSource.STEP,
                    ),
                )
            }
        },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        ),
    ) {
        Icon(
            imageVector = if (isPlus) Icons.Rounded.Add else Icons.Rounded.Remove,
            contentDescription = stringResource(
                if (isPlus) R.string.episode_player_speed_faster else R.string.episode_player_speed_slower,
            ),
        )
    }
}

@Composable
private fun SpeedPresetPill(
    modifier: Modifier,
    preset: Float,
    isSelected: Boolean,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
) {
    val isNormal = preset == NORMAL_SPEED
    val number = speedNumberText(
        speed = preset,
        minFractionDigits = PRESET_MIN_FRACTION_DIGITS,
    )
    val speedLabel = stringResource(R.string.episode_player_speed_value, number)
    val normalLabel = stringResource(R.string.episode_player_speed_normal)
    val normalSpeedLabel = stringResource(R.string.episode_player_speed_normal_value, speedLabel, normalLabel)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            selected = isSelected,
            onClick = {
                onEvent(
                    EpisodePlayerUiEvent.OnSpeedChange(
                        speed = preset,
                        source = EpisodeSpeedChangeSource.PRESET,
                    ),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(presetHeight)
                .semantics {
                    role = Role.RadioButton
                    contentDescription = if (isNormal) normalSpeedLabel else speedLabel
                },
            shape = CircleShape,
            color = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    modifier = Modifier.clearAndSetSemantics {},
                    text = number,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(
            modifier = Modifier
                .heightIn(min = presetCaptionHeight)
                .clearAndSetSemantics {},
            text = if (isNormal) normalLabel else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
