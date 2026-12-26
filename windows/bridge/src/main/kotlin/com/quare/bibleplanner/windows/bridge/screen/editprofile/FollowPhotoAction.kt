package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction

// Why: the ViewModel leaves these to its UI: the choice of a photo closes once it changed, and gives way to the crop.
internal fun Navigator.follow(action: ProfilePhotoUiAction) {
    when (action) {
        ProfilePhotoUiAction.PhotoChanged -> navigateBack()

        is ProfilePhotoUiAction.OpenCrop -> navigateReplacingTop(action.route)

        ProfilePhotoUiAction.LaunchGalleryPicker,
        ProfilePhotoUiAction.LaunchCameraPicker,
        is ProfilePhotoUiAction.ShowSnackbar,
        -> Unit
    }
}
