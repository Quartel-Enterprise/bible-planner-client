package com.quare.bibleplanner.android.feature.editprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseButton
import com.quare.bibleplanner.android.designsystem.sheet.SheetOrSidePanel
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent

@Composable
internal fun EditPhotoSourceContent(
    profile: UserProfile?,
    isCameraAvailable: Boolean,
    onDismiss: () -> Unit,
    onEvent: (ProfilePhotoUiEvent) -> Unit,
) {
    val sheetCloseGuard = rememberSheetCloseGuard()
    // Why: held outside the sheet's two forms, so a rotation between them keeps the position.
    val scrollState = rememberScrollState()
    SheetOrSidePanel(
        sheetCloseGuard = sheetCloseGuard,
        onDismiss = onDismiss,
    ) { hasCloseButton ->
        Column(
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.edit_profile_photo_title),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                )
                if (hasCloseButton) {
                    SheetCloseButton(onClick = { sheetCloseGuard.close(onDismiss) })
                }
            }
            SegmentedListColumn {
                if (profile?.hasProviderPhoto == true && !profile.isUsingProviderPhoto) {
                    SheetOptionRow(
                        icon = Icons.Rounded.AccountCircle,
                        text = stringResource(R.string.edit_profile_photo_use_provider),
                        // Why: the ViewModel pops the sheet when the photo changes; a second tap would pop the screen below.
                        onClick = { sheetCloseGuard.close { onEvent(ProfilePhotoUiEvent.OnUseProviderPhotoClick) } },
                    )
                }
                SheetOptionRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    text = stringResource(R.string.edit_profile_photo_gallery),
                    onClick = { onEvent(ProfilePhotoUiEvent.OnPickFromGalleryClick) },
                )
                if (isCameraAvailable) {
                    SheetOptionRow(
                        icon = Icons.Rounded.PhotoCamera,
                        text = stringResource(R.string.edit_profile_photo_camera),
                        onClick = { onEvent(ProfilePhotoUiEvent.OnTakePhotoClick) },
                    )
                }
                if (profile?.hasVisiblePhoto == true) {
                    SheetOptionRow(
                        icon = Icons.Rounded.Delete,
                        text = stringResource(R.string.edit_profile_photo_remove),
                        onClick = { sheetCloseGuard.close { onEvent(ProfilePhotoUiEvent.OnRemovePhotoClick) } },
                        // Why: this one removes the photo at once, with no dialog in between, so its label stays red.
                        textColor = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
