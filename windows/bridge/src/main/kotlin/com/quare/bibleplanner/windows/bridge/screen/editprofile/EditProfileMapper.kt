package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.profile.domain.model.displayNameOrNull
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.ImageResult
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiState
import com.quare.bibleplanner.windows.bridge.screen.profile.toPhotoUrl
import io.github.vinceglb.filekit.PlatformFile
import software.quare.loadable.Loadable
import software.quare.loadable.valueOrNull
import java.io.File

internal class EditProfileMapper {
    fun mapEvent(event: EditProfileEvent): EditProfileUiEvent = when (event) {
        EditProfileEvent.ChangeName -> EditProfileUiEvent.OnChangeNameClick
        EditProfileEvent.ChangePhoto -> EditProfileUiEvent.OnChangeImageClick
        EditProfileEvent.Close -> EditProfileUiEvent.OnClose
    }

    fun mapName(state: EditNameUiState): EditNameState = EditNameState(
        isLoaded = state.currentName !is Loadable.Loading,
        name = state.currentName.valueOrNull(),
    )

    fun mapNameEvent(event: EditNameEvent): EditNameUiEvent = when (event) {
        is EditNameEvent.Save -> EditNameUiEvent.OnSaveClick(event.name)
        EditNameEvent.Cancel -> EditNameUiEvent.OnCancel
    }

    fun mapNameAction(action: EditNameUiAction): EditNameAction = when (action) {
        EditNameUiAction.NotifyNameUpdated -> EditNameAction.Saved
    }

    fun mapPhoto(state: ProfilePhotoUiState): PhotoSourceState {
        val profile: UserProfile? = state.profile.valueOrNull()
        return PhotoSourceState(
            name = profile?.displayNameOrNull,
            photoUrl = profile?.avatar?.toPhotoUrl(),
            canUseProvider = profile != null && profile.hasProviderPhoto && !profile.isUsingProviderPhoto,
            canRemove = profile?.hasVisiblePhoto == true,
        )
    }

    // Why: null for the close, which the ViewModel leaves to its UI.
    fun mapPhotoEventOrNull(event: PhotoSourceEvent): ProfilePhotoUiEvent? = when (event) {
        PhotoSourceEvent.UseProvider -> ProfilePhotoUiEvent.OnUseProviderPhotoClick
        PhotoSourceEvent.Remove -> ProfilePhotoUiEvent.OnRemovePhotoClick
        PhotoSourceEvent.OpenPicker -> ProfilePhotoUiEvent.OnPickFromGalleryClick
        is PhotoSourceEvent.Pick -> ProfilePhotoUiEvent.OnImagePicked(PlatformFile(File(event.path)))
        PhotoSourceEvent.Close -> null
    }

    // Why: null for what navigates (see FollowPhotoAction.kt) and for the pickers, which the app opens by itself.
    fun mapPhotoActionOrNull(action: ProfilePhotoUiAction): PhotoAction? =
        (action as? ProfilePhotoUiAction.ShowSnackbar)?.let { shown -> PhotoAction.Notify(shown.message) }

    fun mapCrop(
        state: CropPhotoUiState,
        path: String,
    ): CropPhotoState {
        val image = (state.image as? ImageResult.Loaded)?.image
        return CropPhotoState(
            path = path,
            width = image?.width ?: 0,
            height = image?.height ?: 0,
            zoom = state.zoom,
            minZoom = state.zoomRange.start,
            maxZoom = state.zoomRange.endInclusive,
            offsetX = state.offsetX,
            offsetY = state.offsetY,
            rotation = state.orientation.rotationDegrees,
            scaleX = state.orientation.horizontalScale,
            scaleY = state.orientation.verticalScale,
        )
    }

    fun mapCropEvent(event: CropPhotoEvent): CropPhotoUiEvent = when (event) {
        // Why: the ViewModel only keeps the circle, so its square stands for the area around it.
        is CropPhotoEvent.Measure -> CropPhotoUiEvent.OnViewportMeasured(
            areaWidth = event.circleDiameter,
            areaHeight = event.circleDiameter,
            circleDiameter = event.circleDiameter,
        )

        is CropPhotoEvent.Move -> CropPhotoUiEvent.OnTransform(
            panX = event.x,
            panY = event.y,
            zoomChange = event.zoomChange,
        )

        is CropPhotoEvent.Zoom -> CropPhotoUiEvent.OnZoomChanged(event.zoom)

        CropPhotoEvent.FlipHorizontal -> CropPhotoUiEvent.OnFlipHorizontalClick

        CropPhotoEvent.FlipVertical -> CropPhotoUiEvent.OnFlipVerticalClick

        CropPhotoEvent.Rotate -> CropPhotoUiEvent.OnRotateClick

        CropPhotoEvent.FailToDecode -> CropPhotoUiEvent.OnPhotoDecodeFailed

        CropPhotoEvent.Confirm -> CropPhotoUiEvent.OnConfirmClick

        CropPhotoEvent.Cancel -> CropPhotoUiEvent.OnCancelClick
    }

    fun mapCropAction(action: CropPhotoUiAction): PhotoAction = when (action) {
        is CropPhotoUiAction.ShowSnackbar -> PhotoAction.Notify(action.message)
    }
}
