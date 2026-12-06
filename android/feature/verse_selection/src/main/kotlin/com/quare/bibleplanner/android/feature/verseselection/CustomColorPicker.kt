package com.quare.bibleplanner.android.feature.verseselection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.colorpicker.HueBar
import com.quare.bibleplanner.android.designsystem.colorpicker.SaturationLightnessLabels
import com.quare.bibleplanner.android.designsystem.colorpicker.SaturationLightnessPicker
import com.quare.bibleplanner.android.designsystem.highlight.toSwatchColor
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorInput
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent

private const val PREVIEW_RING_ALPHA = 0.12f
private val previewSize = 46.dp
private val previewRingWidth = 2.dp

@Composable
internal fun CustomColorPicker(
    color: CustomColorUiModel,
    onEvent: (VerseSelectionUiEvent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SaturationLightnessPicker(
                hue = color.hue,
                saturation = color.saturation,
                lightness = color.lightness,
                saturationRange = HighlightColor.Custom.MIN_SATURATION..HighlightColor.Custom.MAX_SATURATION,
                lightnessRange = HighlightColor.Custom.MIN_LIGHTNESS..HighlightColor.Custom.MAX_LIGHTNESS,
                labels = SaturationLightnessLabels(
                    description = stringResource(R.string.verse_selection_saturation_brightness),
                    state = stringResource(
                        R.string.verse_selection_saturation_brightness_state,
                        color.saturation,
                        color.lightness,
                    ),
                    moreSaturation = stringResource(R.string.verse_selection_more_saturation),
                    lessSaturation = stringResource(R.string.verse_selection_less_saturation),
                    lighter = stringResource(R.string.verse_selection_lighter),
                    darker = stringResource(R.string.verse_selection_darker),
                ),
                onColorChange = { saturation, lightness ->
                    onEvent(
                        VerseSelectionUiEvent.OnCustomColorChange(
                            hue = color.hue,
                            saturation = saturation,
                            lightness = lightness,
                        ),
                    )
                },
            )
            HueBar(
                modifier = Modifier.padding(vertical = 4.dp),
                hue = color.hue,
                onHueChange = { hue ->
                    onEvent(
                        VerseSelectionUiEvent.OnCustomColorChange(
                            hue = hue,
                            saturation = color.saturation,
                            lightness = color.lightness,
                        ),
                    )
                },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(previewSize)
                        .background(
                            color = HighlightColor
                                .Custom(
                                    hue = color.hue,
                                    saturation = color.saturation,
                                    lightness = color.lightness,
                                ).toSwatchColor(),
                            shape = CircleShape,
                        ).border(
                            width = previewRingWidth,
                            color = Color.Black.copy(alpha = PREVIEW_RING_ALPHA),
                            shape = CircleShape,
                        ),
                )
                CustomColorCodeField(
                    modifier = Modifier.weight(1f),
                    color = color,
                    onEvent = onEvent,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onEvent(VerseSelectionUiEvent.OnCustomColorCancelClick) },
                ) {
                    Text(text = stringResource(R.string.verse_selection_cancel))
                }
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = color.isApplyEnabled,
                    onClick = { onEvent(VerseSelectionUiEvent.OnCustomColorApplyClick) },
                ) {
                    Text(text = stringResource(R.string.verse_selection_apply_color))
                }
            }
        }
    }
}

/*
 * Why: the field keeps its own text so the caret stays put while typing, and takes the colour's code back only
 * when the square or the hue bar moved it.
 */
@Composable
private fun CustomColorCodeField(
    color: CustomColorUiModel,
    onEvent: (VerseSelectionUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(color.code) }
    LaunchedEffect(color.code, color.input) {
        if (color.input == CustomColorInput.SLIDERS) text = color.code
    }
    val error = color.codeError
    OutlinedTextField(
        modifier = modifier,
        value = text,
        onValueChange = { newText ->
            text = newText
            onEvent(VerseSelectionUiEvent.OnCustomColorCodeChange(newText))
        },
        label = { Text(text = stringResource(R.string.verse_selection_color_code)) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let {
            {
                Text(
                    text = stringResource(
                        if (it == CustomColorCodeError.NOT_A_CODE) {
                            R.string.verse_selection_color_code_error
                        } else {
                            R.string.verse_selection_color_rgb_error
                        },
                    ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
    )
}
