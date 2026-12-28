package com.quare.bibleplanner.android.feature.shareverse

import android.content.ActivityNotFoundException
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.layout.LocalWideDialog
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.navigation.getWideDialogMaxWidth
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.model.route.getWideDialogPane
import com.quare.bibleplanner.core.model.route.toShareVerseRoute
import com.quare.bibleplanner.core.utils.shareContent
import com.quare.bibleplanner.feature.verse.share.presentation.ShareVerseViewModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ImageSaveResult
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.IOException

private val dialogMaxWidth = 760.dp

internal fun ShareVerseNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane(),
) {
    val viewModel = koinViewModel<ShareVerseViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsState()
    val actionGuard = remember { ShareActionGuard() }
    ActionCollector(viewModel.uiAction) { uiAction ->
        if (uiAction is ShareVerseUiAction.ShareText) {
            actionGuard.isSharing = launchShare(message = uiAction.content.shareText)
        }
    }
    ExpressiveTheme {
        ShareVerseContent(
            uiState = uiState,
            actionGuard = actionGuard,
            onEvent = { event ->
                if (event == ShareVerseUiEvent.OnShareAsTextClick) {
                    if (!actionGuard.isBusy) {
                        actionGuard.isSharing = true
                        viewModel.onEvent(event)
                    }
                } else {
                    viewModel.onEvent(event)
                }
            },
        )
    }
}

internal fun ShareVerseImageNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    // Why: a page on phones, where Share stays in view; a dialog, wide enough for the card beside the options, elsewhere.
    metadata = getWideDialogPane() + getWideDialogMaxWidth(dialogMaxWidth),
) {
    val viewModel = koinViewModel<ShareVerseViewModel> {
        parametersOf(toShareVerseRoute())
    }
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val actionGuard = remember { ShareActionGuard() }
    val wideDialog = LocalWideDialog.current
    // Why: one guard for the X, the back and a tap outside: a second close would pop the share sheet below too.
    val closeGuard = rememberSheetCloseGuard()
    val onClose = { closeGuard.close { viewModel.onEvent(ShareVerseUiEvent.OnDismiss) } }
    SideEffect { wideDialog?.onDismissRequest = onClose }
    ShareVerseImageActionCollector(
        viewModel = viewModel,
        actionGuard = actionGuard,
        snackbarHostState = snackbarHostState,
    )
    ExpressiveTheme {
        ShareVerseImageContent(
            uiState = uiState,
            isDialog = wideDialog != null,
            isClosing = closeGuard.isClosing,
            onClose = onClose,
            actionGuard = actionGuard,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}

@Composable
private fun ShareVerseImageActionCollector(
    viewModel: ShareVerseViewModel,
    actionGuard: ShareActionGuard,
    snackbarHostState: SnackbarHostState,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val showMessage: (Int) -> Unit = { messageRes ->
        coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(messageRes)) }
    }
    // Why: a second picker launched while the first is open would answer only one of them.
    var isPickingPhoto by remember { mutableStateOf(false) }
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        isPickingPhoto = false
        viewModel.onEvent(ShareVerseUiEvent.OnPhotoPicked(file))
    }
    val saveImage = rememberImageSaver { result ->
        actionGuard.isSaving = false
        result.toMessageRes()?.let(showMessage)
    }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ShareVerseUiAction.ShareText -> launchShare(message = uiAction.content.shareText)

            is ShareVerseUiAction.ShareImage -> {
                actionGuard.isSharing = launchShare(
                    message = uiAction.content.shareText,
                    imageBytes = uiAction.imageBytes,
                )
            }

            is ShareVerseUiAction.SaveImage -> saveImage(uiAction.imageBytes, uiAction.fileName)

            ShareVerseUiAction.LaunchPhotoPicker -> if (!isPickingPhoto) {
                isPickingPhoto = true
                photoPicker.launch()
            }

            ShareVerseUiAction.NotifyPhotoLoadFailed -> showMessage(R.string.share_verse_photo_load_failed)
        }
    }
}

private fun launchShare(
    message: String,
    imageBytes: ByteArray? = null,
): Boolean = try {
    shareContent(
        message = message,
        imageBytes = imageBytes,
    )
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
} catch (_: IOException) {
    // Why: the image is staged in the cache before the share sheet opens, and a full disk must not crash the app.
    false
}

@StringRes
private fun ImageSaveResult.toMessageRes(): Int? = when (this) {
    ImageSaveResult.SAVED -> R.string.share_verse_image_saved
    ImageSaveResult.FAILED -> R.string.share_verse_image_save_failed
    ImageSaveResult.CANCELLED -> null
}
