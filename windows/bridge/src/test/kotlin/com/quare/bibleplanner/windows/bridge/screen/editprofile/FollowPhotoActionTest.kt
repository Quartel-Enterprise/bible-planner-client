package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiAction
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class FollowPhotoActionTest {
    private lateinit var navigator: Navigator
    private lateinit var commands: List<NavigationCommand>

    @Test
    fun `GIVEN a photo that changed WHEN following the action THEN goes back`() = runTest {
        // Given
        prepareScenario()

        // When
        navigator.follow(ProfilePhotoUiAction.PhotoChanged)
        runCurrent()

        // Then
        assertEquals(
            listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(EditPhotoSourceNavRoute)),
            commands,
        )
    }

    @Test
    fun `GIVEN a picked photo WHEN following the action THEN gives way to its crop`() = runTest {
        // Given
        prepareScenario()
        val route = CropPhotoNavRoute(PlatformFile(File("C:/photo.jpg")))

        // When
        navigator.follow(ProfilePhotoUiAction.OpenCrop(route))
        runCurrent()

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.NavigateReplacing(
                    current = EditPhotoSourceNavRoute,
                    route = route,
                ),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN the pickers and a message WHEN following the actions THEN navigates nowhere`() = runTest {
        // Given
        prepareScenario()
        val actions = listOf(
            ProfilePhotoUiAction.LaunchGalleryPicker,
            ProfilePhotoUiAction.LaunchCameraPicker,
            ProfilePhotoUiAction.ShowSnackbar(EditProfileMessage.PHOTO_TOO_LARGE),
        )

        // When
        actions.forEach(navigator::follow)
        runCurrent()

        // Then
        assertEquals(emptyList(), commands)
    }

    private fun TestScope.prepareScenario() {
        navigator = Navigator()
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { command -> collected += command } }
        }
    }
}
