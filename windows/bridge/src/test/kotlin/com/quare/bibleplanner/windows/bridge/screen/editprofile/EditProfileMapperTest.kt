package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.core.image.PhotoOrientation
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditNameUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.ImageResult
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiState
import io.github.vinceglb.filekit.PlatformFile
import software.quare.loadable.Loadable
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EditProfileMapperTest {
    private val mapper = EditProfileMapper()
    private val path = "C:/photo.jpg"

    @Test
    fun `GIVEN every event of the profile WHEN mapping them THEN each becomes the matching one`() {
        // Given
        val events = listOf(
            EditProfileEvent.ChangeName,
            EditProfileEvent.ChangePhoto,
            EditProfileEvent.Close,
        )

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf<EditProfileUiEvent>(
                EditProfileUiEvent.OnChangeNameClick,
                EditProfileUiEvent.OnChangeImageClick,
                EditProfileUiEvent.OnClose,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a name that loads or is missing or is there WHEN mapping it THEN tells the three apart`() {
        // Given
        val states = listOf(
            Loadable.Loading,
            Loadable.Loaded(null),
            Loadable.Loaded("Ana"),
        ).map { name -> EditNameUiState(currentName = name) }

        // When
        val mapped = states.map(mapper::mapName)

        // Then
        assertEquals(
            listOf(
                EditNameState(
                    isLoaded = false,
                    name = null,
                ),
                EditNameState(
                    isLoaded = true,
                    name = null,
                ),
                EditNameState(
                    isLoaded = true,
                    name = "Ana",
                ),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the events of the name WHEN mapping them THEN saves the name or cancels`() {
        // Given
        val events = listOf(EditNameEvent.Save("Ana Maria"), EditNameEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapNameEvent)

        // Then
        assertEquals(
            listOf<EditNameUiEvent>(EditNameUiEvent.OnSaveClick("Ana Maria"), EditNameUiEvent.OnCancel),
            mapped,
        )
    }

    @Test
    fun `GIVEN a name that was updated WHEN mapping its action THEN it is saved`() {
        // Given
        val action = EditNameUiAction.NotifyNameUpdated

        // When
        val mapped = mapper.mapNameAction(action)

        // Then
        assertEquals<EditNameAction>(EditNameAction.Saved, mapped)
    }

    @Test
    fun `GIVEN a profile that loads or is missing WHEN mapping the photo THEN there is nothing in it`() {
        // Given
        val profiles = listOf(Loadable.Loading, Loadable.Loaded(null))

        // When
        val mapped = profiles.map(::mapPhoto)

        // Then
        val nothing = PhotoSourceState(
            name = null,
            photoUrl = null,
            canUseProvider = false,
            canRemove = false,
        )
        assertEquals(listOf(nothing, nothing), mapped)
    }

    @Test
    fun `GIVEN a photo uploaded or pending or missing WHEN mapping it THEN has its address or bytes or none`() {
        // Given
        val profiles = listOf(
            AvatarSource.Remote("https://example.com/ana.jpg"),
            AvatarSource.Pending(byteArrayOf(1, 2, 3)),
            AvatarSource.None,
        ).map { avatar -> profile(avatar = avatar) }

        // When
        val urls = profiles.map { profile -> mapPhoto(Loadable.Loaded(profile)).photoUrl }

        // Then
        assertEquals(listOf("https://example.com/ana.jpg", "data:image/jpeg;base64,AQID", null), urls)
    }

    @Test
    fun `GIVEN people with a name and a blank one and none WHEN mapping the photo THEN only one has it`() {
        // Given
        val profiles = listOf("Ana", "  ", null).map { name -> profile(displayName = name) }

        // When
        val names = profiles.map { profile -> mapPhoto(Loadable.Loaded(profile)).name }

        // Then
        assertEquals(listOf("Ana", null, null), names)
    }

    @Test
    fun `GIVEN a photo of the provider in use or not or missing WHEN mapping it THEN is offered only when unused`() {
        // Given
        val profiles = listOf(
            profile(
                hasProviderPhoto = true,
                isUsingProviderPhoto = false,
            ),
            profile(
                hasProviderPhoto = true,
                isUsingProviderPhoto = true,
            ),
            profile(
                hasProviderPhoto = false,
                isUsingProviderPhoto = false,
            ),
        )

        // When
        val offers = profiles.map { profile -> mapPhoto(Loadable.Loaded(profile)).canUseProvider }

        // Then
        assertEquals(listOf(true, false, false), offers)
    }

    @Test
    fun `GIVEN a photo that shows or not WHEN mapping it THEN can be removed only when it shows`() {
        // Given
        val profiles = listOf(true, false).map { hasPhoto -> profile(hasVisiblePhoto = hasPhoto) }

        // When
        val removals = profiles.map { profile -> mapPhoto(Loadable.Loaded(profile)).canRemove }

        // Then
        assertEquals(listOf(true, false), removals)
    }

    @Test
    fun `GIVEN every event of the photo WHEN mapping them THEN each becomes the matching one and closing none`() {
        // Given
        val events = listOf(
            PhotoSourceEvent.UseProvider,
            PhotoSourceEvent.Remove,
            PhotoSourceEvent.OpenPicker,
            PhotoSourceEvent.Pick(path),
            PhotoSourceEvent.Close,
        )

        // When
        val mapped = events.map(mapper::mapPhotoEventOrNull)

        // Then
        assertEquals(
            listOf(
                ProfilePhotoUiEvent.OnUseProviderPhotoClick,
                ProfilePhotoUiEvent.OnRemovePhotoClick,
                ProfilePhotoUiEvent.OnPickFromGalleryClick,
                ProfilePhotoUiEvent.OnImagePicked(PlatformFile(File(path))),
                null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every message WHEN mapping the actions of the photo and the crop THEN cross with that message`() {
        // Given
        val messages = EditProfileMessage.entries

        // When
        val mapped = messages.map { message ->
            listOf(
                mapper.mapPhotoActionOrNull(ProfilePhotoUiAction.ShowSnackbar(message)),
                mapper.mapCropAction(CropPhotoUiAction.ShowSnackbar(message)),
            )
        }

        // Then
        assertEquals(
            messages.map { message -> List(2) { PhotoAction.Notify(message) } },
            mapped,
        )
    }

    @Test
    fun `GIVEN the actions that navigate or open a picker WHEN mapping them THEN give nothing`() {
        // Given
        val actions = listOf(
            ProfilePhotoUiAction.PhotoChanged,
            ProfilePhotoUiAction.OpenCrop(CropPhotoNavRoute(PlatformFile(File(path)))),
            ProfilePhotoUiAction.LaunchGalleryPicker,
            ProfilePhotoUiAction.LaunchCameraPicker,
        )

        // When
        val mapped = actions.mapNotNull(mapper::mapPhotoActionOrNull)

        // Then
        assertEquals(emptyList(), mapped)
    }

    @Test
    fun `GIVEN a loaded photo moved and turned and mirrored WHEN mapping the crop THEN has each value`() {
        // Given
        val image = ImageResult.Loaded(
            EncodedImage(
                bytes = byteArrayOf(1),
                width = 800,
                height = 600,
            ),
        )
        val state = cropState(image)

        // When
        val mapped = mapper.mapCrop(
            state = state,
            path = path,
        )

        // Then
        assertEquals(
            CropPhotoState(
                path = path,
                width = 800,
                height = 600,
                zoom = 1.5f,
                minZoom = 1f,
                maxZoom = 3f,
                offsetX = 10.5f,
                offsetY = -4f,
                rotation = 90,
                scaleX = -1f,
                scaleY = 1f,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a photo mirrored vertically alone WHEN mapping the crop THEN only its vertical scale is negative`() {
        // Given
        val state = cropState(ImageResult.Loading).copy(
            orientation = PhotoOrientation(
                rotationDegrees = 0,
                isFlippedHorizontally = false,
                isFlippedVertically = true,
            ),
        )

        // When
        val mapped = mapper.mapCrop(
            state = state,
            path = path,
        )

        // Then
        assertEquals(1f to -1f, mapped.scaleX to mapped.scaleY)
    }

    @Test
    fun `GIVEN a photo that loads or failed WHEN mapping the crop THEN has no size`() {
        // Given
        val states = listOf(ImageResult.Loading, ImageResult.Failed).map(::cropState)

        // When
        val sizes = states.map { state ->
            val mapped = mapper.mapCrop(
                state = state,
                path = path,
            )
            mapped.width to mapped.height
        }

        // Then
        assertEquals(listOf(0 to 0, 0 to 0), sizes)
    }

    @Test
    fun `GIVEN the circle measured WHEN mapping its event THEN sends its diameter`() {
        // Given
        val event = CropPhotoEvent.Measure(circleDiameter = 320f)

        // When
        val mapped = mapper.mapCropEvent(event)

        // Then
        assertEquals(320f, (mapped as CropPhotoUiEvent.OnViewportMeasured).circleDiameter)
    }

    @Test
    fun `GIVEN every other event of the crop WHEN mapping them THEN each becomes the matching one`() {
        // Given
        val events = listOf(
            CropPhotoEvent.Move(
                x = 3.5f,
                y = -2f,
                zoomChange = 1.25f,
            ),
            CropPhotoEvent.Zoom(2.5f),
            CropPhotoEvent.FlipHorizontal,
            CropPhotoEvent.FlipVertical,
            CropPhotoEvent.Rotate,
            CropPhotoEvent.FailToDecode,
            CropPhotoEvent.Confirm,
            CropPhotoEvent.Cancel,
        )

        // When
        val mapped = events.map(mapper::mapCropEvent)

        // Then
        assertEquals(
            listOf<CropPhotoUiEvent>(
                CropPhotoUiEvent.OnTransform(
                    panX = 3.5f,
                    panY = -2f,
                    zoomChange = 1.25f,
                ),
                CropPhotoUiEvent.OnZoomChanged(2.5f),
                CropPhotoUiEvent.OnFlipHorizontalClick,
                CropPhotoUiEvent.OnFlipVerticalClick,
                CropPhotoUiEvent.OnRotateClick,
                CropPhotoUiEvent.OnPhotoDecodeFailed,
                CropPhotoUiEvent.OnConfirmClick,
                CropPhotoUiEvent.OnCancelClick,
            ),
            mapped,
        )
    }

    private fun mapPhoto(profile: Loadable<UserProfile?>): PhotoSourceState = mapper.mapPhoto(
        ProfilePhotoUiState(
            profile = profile,
            isCameraAvailable = false,
        ),
    )

    private fun profile(
        displayName: String? = "Ana",
        avatar: AvatarSource = AvatarSource.None,
        hasVisiblePhoto: Boolean = true,
        hasProviderPhoto: Boolean = false,
        isUsingProviderPhoto: Boolean = false,
    ): UserProfile = UserProfile(
        userId = "user-1",
        displayName = displayName,
        email = "ana@example.com",
        avatar = avatar,
        hasVisiblePhoto = hasVisiblePhoto,
        hasProviderPhoto = hasProviderPhoto,
        isUsingProviderPhoto = isUsingProviderPhoto,
        provider = "google",
    )

    private fun cropState(image: ImageResult): CropPhotoUiState = CropPhotoUiState(
        image = image,
        zoom = 1.5f,
        zoomRange = 1f..3f,
        offsetX = 10.5f,
        offsetY = -4f,
        orientation = PhotoOrientation(
            rotationDegrees = 90,
            isFlippedHorizontally = true,
            isFlippedVertically = false,
        ),
    )
}
