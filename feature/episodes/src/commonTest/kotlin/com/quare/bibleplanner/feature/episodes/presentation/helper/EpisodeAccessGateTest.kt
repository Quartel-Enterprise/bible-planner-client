package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeAccessGateTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var gate: EpisodeAccessGate
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN the free introduction and a signed-out user WHEN requesting access THEN allows it silently`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            val isAllowed = gate.requestAccess(
                bookId = BookId.GEN,
                episode = episode(0),
                isPro = false,
            )

            // Then
            assertTrue(isAllowed)
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN requesting access to a Pro episode THEN allows it silently`() = runTest(testDispatcher) {
        // Given
        prepareScenario(userId = "user-1")

        // When
        val isAllowed = gate.requestAccess(
            bookId = BookId.GEN,
            episode = episode(3),
            isPro = true,
        )

        // Then
        assertTrue(isAllowed)
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a signed-in free user WHEN requesting a Pro episode THEN tracks the lock and opens the paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = "user-1")

            // When
            val isAllowed = gate.requestAccess(
                bookId = BookId.GEN,
                episode = episode(3),
                isPro = false,
            )

            // Then
            assertFalse(isAllowed)
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 3,
                        "reason" to "not_pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a signed-out user WHEN requesting a Pro episode THEN opens the paywall and the login warning over it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            val isAllowed = gate.requestAccess(
                bookId = BookId.FIRST_SA,
                episode = episode(2),
                isPro = false,
            )

            // Then
            assertFalse(isAllowed)
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Episodes.key)),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "first_sa",
                        "episode_number" to 2,
                        "reason" to "signed_out",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN requesting to download the free introduction THEN allows it silently`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = "user-1")

            // When
            val isAllowed = gate.requestDownloadAccess(
                bookId = BookId.GEN,
                episodeNumber = 0,
                isPro = true,
            )

            // Then
            assertTrue(isAllowed)
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a free user WHEN requesting to download the introduction THEN tracks the lock and opens the paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = "user-1")

            // When
            val isAllowed = gate.requestDownloadAccess(
                bookId = BookId.GEN,
                episodeNumber = 0,
                isPro = false,
            )

            // Then
            assertFalse(isAllowed)
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "reason" to "not_pro",
                        "source" to "download",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a signed-out user WHEN requesting to download THEN opens the paywall and the login warning over it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            val isAllowed = gate.requestDownloadAccess(
                bookId = BookId.FIRST_SA,
                episodeNumber = 5,
                isPro = false,
            )

            // Then
            assertFalse(isAllowed)
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Episodes.key)),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "first_sa",
                        "episode_number" to 5,
                        "reason" to "signed_out",
                        "source" to "download",
                    ),
                ),
                trackedEvents,
            )
        }

    private fun TestScope.prepareScenario(userId: String?) {
        val navigator = Navigator()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        gate = EpisodeAccessGate(
            getAuthenticatedUserId = { userId },
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
    }
}
