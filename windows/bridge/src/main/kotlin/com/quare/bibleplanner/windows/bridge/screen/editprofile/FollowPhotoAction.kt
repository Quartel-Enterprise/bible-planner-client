package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction

/*
 * Why: the ViewModel leaves these to its UI: the choice of a photo closes once it changed, and gives way to the crop. Each
 * names the choice's own route (the photo enlarged has the same choices), since it may have been closed meanwhile, and the
 * page under it must stay.
 */
internal fun Navigator.follow(
    action: ProfilePhotoUiAction,
    current: NavRoute,
) {
    when (action) {
        ProfilePhotoUiAction.PhotoChanged -> navigateBackFrom(current)

        is ProfilePhotoUiAction.OpenCrop -> navigateReplacing(
            current = current,
            route = action.route,
        )

        ProfilePhotoUiAction.LaunchGalleryPicker,
        ProfilePhotoUiAction.LaunchCameraPicker,
        is ProfilePhotoUiAction.ShowSnackbar,
        -> Unit
    }
}
