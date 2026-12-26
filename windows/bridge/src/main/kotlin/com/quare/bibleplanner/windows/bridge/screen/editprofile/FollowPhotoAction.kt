package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction

/*
 * Why: the ViewModel leaves these to its UI: the choice of a photo closes once it changed, and gives way to the crop. Each
 * names the choice's own route, since it may have been closed meanwhile, and the page under it must stay.
 */
internal fun Navigator.follow(action: ProfilePhotoUiAction) {
    when (action) {
        ProfilePhotoUiAction.PhotoChanged -> navigateBackFrom(EditPhotoSourceNavRoute)

        is ProfilePhotoUiAction.OpenCrop -> navigateReplacing(
            current = EditPhotoSourceNavRoute,
            route = action.route,
        )

        ProfilePhotoUiAction.LaunchGalleryPicker,
        ProfilePhotoUiAction.LaunchCameraPicker,
        is ProfilePhotoUiAction.ShowSnackbar,
        -> Unit
    }
}
