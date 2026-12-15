package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeDownloadActionsTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val portugueseGenesisKey = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.PORTUGUESE_BRAZIL,
    )
    private lateinit var actions: EpisodeDownloadActions
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var startedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var cancelledDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var deletedDownloads: MutableList<EpisodeDownloadKeyModel>
    private var deletedAllCount = 0

    @Test
    fun `GIVEN a Pro user WHEN downloading THEN tracks the start and starts the download of the key`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            actions.download(
                key = portugueseGenesisKey,
                isPro = true,
            )

            // Then
            assertEquals(listOf(portugueseGenesisKey), startedDownloads)
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(
                    "episode_download_started" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "pt-BR",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a free user WHEN downloading the free introduction THEN opens the paywall instead`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = "user-1")
            val introductionKey = EpisodeDownloadKeyModel(
                bookId = BookId.GEN,
                episode = 0,
                language = Language.ENGLISH,
            )

            // When
            actions.download(
                key = introductionKey,
                isPro = false,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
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
    fun `GIVEN a signed-out user WHEN downloading THEN opens the paywall and the login warning without downloading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(userId = null)

            // When
            actions.download(
                key = portugueseGenesisKey,
                isPro = false,
            )

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
                    NavigationCommand.Navigate(LoginWarningNavRoute(LoginWarningReason.Episodes.key)),
                ),
                commands,
            )
            assertEquals(listOf("episode_locked"), trackedEvents.map { (name, _) -> name })
        }

    @Test
    fun `GIVEN a download under way WHEN cancelling it THEN tracks the cancel and cancels the key`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            actions.cancel(portugueseGenesisKey)

            // Then
            assertEquals(listOf(portugueseGenesisKey), cancelledDownloads)
            assertEquals(
                listOf(
                    "episode_download_cancelled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "pt-BR",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a downloaded episode WHEN deleting it from the series THEN tracks the source and deletes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            actions.delete(
                key = portugueseGenesisKey,
                source = "episode_series",
            )

            // Then
            assertEquals(listOf(portugueseGenesisKey), deletedDownloads)
            assertEquals(
                listOf(
                    "episode_download_deleted" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "pt-BR",
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a download of another book WHEN deleting it from the list THEN deletes it untracked`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val exodusKey = EpisodeDownloadKeyModel(
                bookId = BookId.EXO,
                episode = 4,
                language = Language.SPANISH,
            )

            // When
            actions.deleteFromList(exodusKey)

            // Then
            assertEquals(listOf(exodusKey), deletedDownloads)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN three downloads WHEN deleting all THEN tracks the count and deletes them all`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val count = 3

            // When
            actions.deleteAll(count)

            // Then
            assertEquals(1, deletedAllCount)
            assertEquals(
                listOf("episode_downloads_deleted_all" to mapOf<String, Any>("count" to 3)),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a download already under way WHEN downloading it again THEN tracks no start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isStartAccepted = false)

            // When
            actions.download(
                key = portugueseGenesisKey,
                isPro = true,
            )

            // Then
            assertEquals(listOf(portugueseGenesisKey), startedDownloads)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a download under way WHEN deleting all THEN tracks it cancelled and counts it in the total`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(cancelledByDeleteAll = listOf(portugueseGenesisKey))

            // When
            actions.deleteAll(2)

            // Then
            assertEquals(
                listOf(
                    "episode_download_cancelled" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "pt-BR",
                    ),
                    "episode_downloads_deleted_all" to mapOf<String, Any>("count" to 3),
                ),
                trackedEvents,
            )
        }

    private fun TestScope.prepareScenario(
        userId: String? = "user-1",
        isStartAccepted: Boolean = true,
        cancelledByDeleteAll: List<EpisodeDownloadKeyModel> = emptyList(),
    ) {
        val navigator = Navigator()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        startedDownloads = mutableListOf()
        cancelledDownloads = mutableListOf()
        deletedDownloads = mutableListOf()
        deletedAllCount = 0
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        actions = EpisodeDownloadActions(
            accessGate = EpisodeAccessGate(
                getAuthenticatedUserId = { userId },
                navigator = navigator,
                trackEvent = trackEvent,
            ),
            startEpisodeDownload = { key -> startedDownloads.add(key) && isStartAccepted },
            cancelEpisodeDownload = { key -> cancelledDownloads += key },
            deleteEpisodeDownload = { key -> deletedDownloads += key },
            deleteAllEpisodeDownloads = {
                deletedAllCount++
                cancelledByDeleteAll
            },
            trackEvent = trackEvent,
        )
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
    }
}
