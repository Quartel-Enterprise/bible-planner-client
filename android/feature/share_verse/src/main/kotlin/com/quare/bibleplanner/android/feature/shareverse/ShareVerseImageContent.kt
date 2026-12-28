package com.quare.bibleplanner.android.feature.shareverse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.image.DecodedImage
import com.quare.bibleplanner.android.designsystem.image.rememberDecodedImage
import com.quare.bibleplanner.android.designsystem.layout.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.theme.toFontFamily
import com.quare.bibleplanner.core.image.encodeToPng
import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Why: the card, the gap and the paddings leave the options the width of their row of fonts.
private val sideBySideMinWidth = 660.dp
private val cardWidth = 242.dp
private val wideCardSlotWidth = 300.dp
private val wideContentGap = 20.dp
private val fontTileSize = 42.dp

/*
 * Why: a page on phones and a dialog on wide windows, both with the actions pinned under what scrolls: under the
 * options in one column, or under the options beside the card. The messages show over what scrolls, above the actions.
 */
@Composable
internal fun ShareVerseImageContent(
    uiState: ShareVerseUiState,
    isDialog: Boolean,
    isClosing: Boolean,
    actionGuard: ShareActionGuard,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onEvent: (ShareVerseUiEvent) -> Unit,
) {
    // Why: above the page and the dialog, so a resize between them keeps the decoded photo.
    val photo = rememberPhotoBackground(uiState.background, onEvent)
    if (isDialog) {
        ShareImageDialogLayout(onClose = onClose) {
            ShareImageBodyContent(
                uiState = uiState,
                photo = photo,
                isClosing = isClosing,
                fillsHeight = !isDialog,
                actionGuard = actionGuard,
                snackbarHostState = snackbarHostState,
                onEvent = onEvent,
                actionsModifier = Modifier,
            )
        }
    } else {
        // Why: the system back must report the dismissal too, and the root would only pop the route.
        BackHandler(onBack = onClose)
        var actionsHeightPx by remember { mutableIntStateOf(0) }
        // Why: the app's own snackbar and cards stay above the actions too.
        ReserveBottomOverlayHeightEffect { actionsHeightPx.toFloat() }
        ShareImagePageLayout(onClose = onClose) {
            ShareImageBodyContent(
                uiState = uiState,
                photo = photo,
                isClosing = isClosing,
                fillsHeight = !isDialog,
                actionGuard = actionGuard,
                snackbarHostState = snackbarHostState,
                onEvent = onEvent,
                // Why: measured with the inset inside, which is none while the mini player already takes it.
                actionsModifier = Modifier
                    .onSizeChanged { size -> actionsHeightPx = size.height }
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            )
        }
    }
}

/*
 * Why: called inside the page and inside the dialog, never above them: the graphics layer must come from the context of
 * the window that draws the card, and a resize moves the screen between the two.
 */
@Composable
private fun ShareImageBodyContent(
    uiState: ShareVerseUiState,
    photo: DecodedImage?,
    isClosing: Boolean,
    fillsHeight: Boolean,
    actionGuard: ShareActionGuard,
    snackbarHostState: SnackbarHostState,
    onEvent: (ShareVerseUiEvent) -> Unit,
    actionsModifier: Modifier,
) {
    val graphicsLayer = rememberGraphicsLayer()
    ShareActionGuardEffect(guard = actionGuard)
    val card: @Composable () -> Unit = {
        CapturedShareCard(
            modifier = Modifier.width(cardWidth),
            uiState = uiState,
            photo = photo?.bitmapOrNull,
            graphicsLayer = graphicsLayer,
        )
    }
    val options: @Composable () -> Unit = {
        ShareImageOptionsSection(
            uiState = uiState,
            photo = photo?.bitmapOrNull,
            onEvent = onEvent,
        )
    }
    val actions: @Composable () -> Unit = {
        ShareActionsRow(
            modifier = Modifier.fillMaxWidth(),
            isReady = isCaptureReady(uiState, photo),
            graphicsLayer = graphicsLayer,
            actionGuard = actionGuard,
            onEvent = onEvent,
        )
    }
    // Why: by the room the content gets, not the window's: on an open foldable the dialog only takes one half.
    BoxWithConstraints(
        // Why: a tap while the composer leaves (a locked option, Share, Save) acts after the screen is gone.
        modifier = Modifier.blockPointerInput(isBlocked = isClosing),
    ) {
        if (maxWidth >= sideBySideMinWidth) {
            ShareImageWideLayout(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                card = card,
                options = options,
                actions = actions,
                actionsModifier = actionsModifier,
                fillsHeight = fillsHeight,
            )
        } else {
            ShareImageNarrowLayout(
                snackbarHostState = snackbarHostState,
                card = card,
                options = options,
                actions = actions,
                actionsModifier = actionsModifier,
                fillsHeight = fillsHeight,
            )
        }
    }
}

@Composable
private fun ShareImageNarrowLayout(
    snackbarHostState: SnackbarHostState,
    card: @Composable () -> Unit,
    options: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    actionsModifier: Modifier,
    fillsHeight: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.weight(
                weight = 1f,
                fill = fillsHeight,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                card()
                options()
            }
            SnackbarHost(
                modifier = Modifier.align(Alignment.BottomCenter),
                hostState = snackbarHostState,
            )
        }
        HorizontalDivider()
        Box(
            modifier = actionsModifier.padding(
                horizontal = 16.dp,
                vertical = 12.dp,
            ),
        ) {
            actions()
        }
    }
}

/*
 * Why: the card keeps its fixed portrait width on wide screens; only the controls grow beside it. The page fills the
 * window, so its actions rest at the bottom; the dialog is as tall as its content.
 */
@Composable
private fun ShareImageWideLayout(
    uiState: ShareVerseUiState,
    snackbarHostState: SnackbarHostState,
    card: @Composable () -> Unit,
    options: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    actionsModifier: Modifier,
    fillsHeight: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(wideContentGap),
    ) {
        Box(
            modifier = Modifier
                .width(wideCardSlotWidth)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            card()
        }
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier.weight(
                    weight = 1f,
                    fill = fillsHeight,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column {
                        Text(
                            text = uiState.reference,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = uiState.versionAbbreviation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    options()
                }
                SnackbarHost(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    hostState = snackbarHostState,
                )
            }
            Box(
                modifier = actionsModifier.padding(
                    top = 4.dp,
                    bottom = 16.dp,
                ),
            ) {
                actions()
            }
        }
    }
}

@Composable
private fun ShareImageOptionsSection(
    uiState: ShareVerseUiState,
    photo: ImageBitmap?,
    onEvent: (ShareVerseUiEvent) -> Unit,
) {
    CardTogglesRow(
        uiState = uiState,
        onEvent = onEvent,
    )
    TypographySection(
        font = uiState.font,
        onFontClick = { font -> onEvent(ShareVerseUiEvent.OnFontClick(font)) },
    )
    ShareBackgroundSection(
        uiState = uiState,
        photo = photo,
        onEvent = onEvent,
    )
}

@Composable
private fun CapturedShareCard(
    uiState: ShareVerseUiState,
    photo: ImageBitmap?,
    graphicsLayer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    ShareVerseCard(
        modifier = modifier.drawWithContent {
            graphicsLayer.record { this@drawWithContent.drawContent() }
            drawLayer(graphicsLayer)
        },
        uiState = uiState,
        photo = photo,
    )
}

@Composable
private fun CardTogglesRow(
    uiState: ShareVerseUiState,
    onEvent: (ShareVerseUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = Alignment.CenterHorizontally,
        ),
    ) {
        if (uiState.streakDays > 0) {
            CardToggleChip(
                label = stringResource(
                    if (uiState.isStreakShown) R.string.share_verse_remove_streak else R.string.share_verse_add_streak,
                ),
                imageVector = Icons.Default.LocalFireDepartment,
                onClick = { onEvent(ShareVerseUiEvent.OnStreakToggleClick) },
            )
        }
        CardToggleChip(
            label = stringResource(
                if (uiState.isWatermarkShown) {
                    R.string.share_verse_remove_watermark
                } else {
                    R.string.share_verse_show_watermark
                },
            ),
            imageVector = when {
                !uiState.isProUser -> Icons.Default.Lock
                uiState.isWatermarkShown -> Icons.Default.VisibilityOff
                else -> Icons.Default.Visibility
            },
            onClick = { onEvent(ShareVerseUiEvent.OnWatermarkToggleClick) },
        )
    }
}

@Composable
private fun CardToggleChip(
    label: String,
    imageVector: ImageVector,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(text = label) },
        leadingIcon = {
            Icon(
                modifier = Modifier.size(AssistChipDefaults.IconSize),
                imageVector = imageVector,
                contentDescription = null,
            )
        },
    )
}

@Composable
private fun TypographySection(
    font: ShareCardFont,
    onFontClick: (ShareCardFont) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ShareSectionLabel(text = stringResource(R.string.share_verse_typography))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareCardFont.entries.forEach { entry ->
                val isSelected = entry == font
                Surface(
                    modifier = Modifier.size(fontTileSize),
                    selected = isSelected,
                    onClick = { onFontClick(entry) },
                    shape = RoundedCornerShape(10.dp),
                    // Why: the Share button is the composer's one filled action, so the chosen font is tonal.
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Aa",
                            fontFamily = entry.toFontFamily(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareActionsRow(
    isReady: Boolean,
    graphicsLayer: GraphicsLayer,
    actionGuard: ShareActionGuard,
    onEvent: (ShareVerseUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    /*
     * Why: PNG compression of a full card takes long enough to drop frames on the main thread, and a failed
     * capture must lift the guard, or Share and Save would stay dead for the rest of the screen.
     */
    val captureCard: ((ByteArray) -> ShareVerseUiEvent) -> Unit = { toEvent ->
        coroutineScope.launch {
            graphicsLayer
                .createPng()
                .onSuccess { imageBytes -> onEvent(toEvent(imageBytes)) }
                .onFailure {
                    actionGuard.isSharing = false
                    actionGuard.isSaving = false
                }
        }
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            modifier = Modifier.weight(1f),
            enabled = isReady,
            onClick = {
                if (!actionGuard.isBusy) {
                    actionGuard.isSharing = true
                    captureCard(ShareVerseUiEvent::OnShareImageReady)
                }
            },
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Default.Share,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = stringResource(R.string.share_verse_action))
        }
        FilledTonalIconButton(
            enabled = isReady,
            onClick = {
                if (!actionGuard.isBusy) {
                    actionGuard.isSaving = true
                    captureCard(ShareVerseUiEvent::OnDownloadImageReady)
                }
            },
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = stringResource(R.string.share_verse_download),
            )
        }
    }
}

@Composable
internal fun ShareSectionLabel(text: String) {
    Text(
        modifier = Modifier.fillMaxWidth(),
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private suspend fun GraphicsLayer.createPng(): Result<ByteArray> = suspendRunCatching {
    val imageBitmap = toImageBitmap()
    withContext(Dispatchers.Default) { imageBitmap.asAndroidBitmap().encodeToPng() }
}

// Why: one decode per screen, shared by the card and its swatch; a photo that fails to decode is reported back.
@Composable
private fun rememberPhotoBackground(
    background: ShareCardBackgroundUiModel,
    onEvent: (ShareVerseUiEvent) -> Unit,
): DecodedImage? = (background as? ShareCardBackgroundUiModel.Photo)?.let { photo ->
    rememberDecodedImage(photo.image) { onEvent(ShareVerseUiEvent.OnPhotoDecodeFailed) }
}

// Why: capturing the card before its photo decodes would share it without the photo.
private fun isCaptureReady(
    uiState: ShareVerseUiState,
    photo: DecodedImage?,
): Boolean = uiState.isReady && (photo == null || photo is DecodedImage.Ready)
