package com.quare.bibleplanner.android.feature.editprofile

import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitCameraFacing
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher

@Composable
internal fun rememberCameraPicker(onResult: (PlatformFile?) -> Unit): () -> Unit {
    val launcher = rememberCameraPickerLauncher(
        onError = { onResult(null) },
        onResult = onResult,
    )
    return { launcher.launch(cameraFacing = FileKitCameraFacing.Front) }
}
