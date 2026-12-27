package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.EditPhotoSourceNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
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
    // Why: both offer the same choices, and each must only close or replace itself.
    private val photoRoutes = listOf(EditPhotoSourceNavRoute, ExpandedPhotoNavRoute)
    private lateinit var navigator: Navigator
    private lateinit var commands: List<NavigationCommand>

    @Test
    fun `GIVEN a photo that changed WHEN following the action from each route THEN closes that one`() = runTest {
        // Given
        prepareScenario()

        // When
        photoRoutes.forEach { current ->
            navigator.follow(
                action = ProfilePhotoUiAction.PhotoChanged,
                current = current,
            )
        }
        runCurrent()

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.NavigateBackFrom(EditPhotoSourceNavRoute),
                NavigationCommand.NavigateBackFrom(ExpandedPhotoNavRoute),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a picked photo WHEN following the action from each route THEN that one gives way to the crop`() =
        runTest {
            // Given
            prepareScenario()
            val route = CropPhotoNavRoute(PlatformFile(File("C:/photo.jpg")))

            // When
            photoRoutes.forEach { current ->
                navigator.follow(
                    action = ProfilePhotoUiAction.OpenCrop(route),
                    current = current,
                )
            }
            runCurrent()

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateReplacing(
                        current = EditPhotoSourceNavRoute,
                        route = route,
                    ),
                    NavigationCommand.NavigateReplacing(
                        current = ExpandedPhotoNavRoute,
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
        actions.forEach { action ->
            navigator.follow(
                action = action,
                current = ExpandedPhotoNavRoute,
            )
        }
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
