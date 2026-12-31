package com.quare.bibleplanner.feature.themeselection.presentation.factory

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.preferences.themeselection.testing.FakeThemeSelectionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ThemeSelectionUiStateFactoryTest {
    private lateinit var factory: ThemeSelectionUiStateFactory

    @Test
    fun `GIVEN the dark theme stored WHEN creating the state THEN marks only the dark option as active`() = runTest {
        // Given
        prepareScenario(theme = Theme.DARK)

        // When
        val state = factory.create().first()

        // Then
        assertEquals(
            listOf(
                Theme.LIGHT to false,
                Theme.DARK to true,
                Theme.SYSTEM to false,
            ),
            state.options.map { it.preference to it.isActive },
        )
    }

    @Test
    fun `GIVEN a logged in user with sync on WHEN creating the state THEN exposes the stored preferences`() = runTest {
        // Given
        prepareScenario(
            contrast = ContrastType.High,
            isSyncEnabled = true,
            userId = "user-1",
            isDynamicColorsEnabled = true,
        )

        // When
        val state = factory.create().first()

        // Then
        assertEquals(ContrastType.High, state.selectedContrast)
        assertTrue(state.isSyncEnabled)
        assertTrue(state.isLoggedIn)
        assertEquals(true, state.isMaterialYouToggleOn)
    }

    @Test
    fun `GIVEN a logged out user WHEN creating the state THEN reports the user as logged out`() = runTest {
        // Given
        prepareScenario(userId = null)

        // When
        val state = factory.create().first()

        // Then
        assertFalse(state.isLoggedIn)
    }

    @Test
    fun `GIVEN material you is not supported WHEN creating the state THEN hides the material you toggle`() = runTest {
        // Given
        prepareScenario(
            isDynamicColorSupported = false,
            isDynamicColorsEnabled = true,
        )

        // When
        val state = factory.create().first()

        // Then
        assertNull(state.isMaterialYouToggleOn)
    }

    @Test
    fun `GIVEN the flag of the covers still loading WHEN creating the state THEN has the preferences and no switch`() =
        runTest {
            // Given
            prepareScenario(
                theme = Theme.DARK,
                coversEnabled = MutableSharedFlow(),
            )

            // When
            val state = factory.create().first()

            // Then
            assertEquals(Theme.DARK, state.options.single { it.isActive }.preference)
            assertNull(state.isCoverAnimationsToggleOn)
        }

    @Test
    fun `GIVEN the covers on WHEN creating the state THEN shows the stored switch`() = runTest {
        // Given
        prepareScenario(
            coversEnabled = flowOf(true),
            areCoverAnimationsEnabled = false,
        )

        // When
        val state = factory.create().first { it.isCoverAnimationsToggleOn != null }

        // Then
        assertEquals(false, state.isCoverAnimationsToggleOn)
    }

    @Test
    fun `GIVEN the switch showing WHEN the covers are turned off THEN hides it`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            val coversEnabled = MutableStateFlow(true)
            prepareScenario(coversEnabled = coversEnabled)
            val switches = mutableListOf<Boolean?>()
            backgroundScope.launch { factory.create().collect { switches += it.isCoverAnimationsToggleOn } }

            // When
            coversEnabled.value = false

            // Then
            assertEquals(listOf(null, true, null), switches)
        }

    private fun prepareScenario(
        theme: Theme = Theme.SYSTEM,
        contrast: ContrastType = ContrastType.Standard,
        isSyncEnabled: Boolean = false,
        userId: String? = "user-1",
        isDynamicColorSupported: Boolean = true,
        isDynamicColorsEnabled: Boolean = false,
        coversEnabled: Flow<Boolean> = flowOf(false),
        areCoverAnimationsEnabled: Boolean = true,
    ) {
        val repository = FakeThemeSelectionRepository(
            initialTheme = theme,
            initialContrast = contrast,
            initialSyncEnabled = isSyncEnabled,
        )
        factory = ThemeSelectionUiStateFactory(
            getThemeOptionFlow = repository::getThemeFlow,
            getIsDynamicColorsEnabledFlow = { flowOf(isDynamicColorsEnabled) },
            getContrastTypeFlow = repository::getContrastTypeFlow,
            isDynamicColorSupported = { isDynamicColorSupported },
            getThemeSyncEnabledFlow = repository::getThemeSyncEnabledFlow,
            observeAuthenticatedUserId = { flowOf(userId) },
            observeCoversEnabled = { coversEnabled },
            observeCoverAnimationsEnabled = { flowOf(areCoverAnimationsEnabled) },
        )
    }
}
