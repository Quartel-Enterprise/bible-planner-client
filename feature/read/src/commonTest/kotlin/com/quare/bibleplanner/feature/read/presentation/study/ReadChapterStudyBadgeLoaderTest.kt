package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.chapterstudy.domain.store.PendingVerseFocusStore
import com.quare.bibleplanner.core.chapterstudy.testing.FakeChapterStudyGenerationCoordinator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.studyunlock.domain.store.StudyUnlockResultStore
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgesUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadChapterStudyBadgeLoaderTest {
    private val requestTime = 1.seconds
    private val freeBadge = ChapterStudyBadgeModel.Free(remaining = 2)

    private lateinit var knownBadges: MutableStateFlow<Map<ChapterStudyTargetModel, ChapterStudyBadgeModel>>
    private lateinit var statusKey: MutableStateFlow<String?>
    private lateinit var isStudyBeside: MutableStateFlow<Boolean>
    private lateinit var visibleChapter: MutableStateFlow<ChapterLocationModel?>
    private lateinit var shownChapters: MutableStateFlow<List<ChapterLocationModel>>
    private lateinit var prefetchedTargets: List<ChapterStudyTargetModel>
    private lateinit var emittedBadges: List<ReadChapterStudyBadgesUiModel>

    @Test
    fun `GIVEN a chapter listed below the one in view WHEN its status is prefetched THEN shows its badge`() = runTest {
        // Given
        prepareScenario(
            shownChapterNumbers = listOf(3, 4),
            onPrefetch = ::answerWithFreeBadge,
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = ReadChapterStudyBadgesUiModel(
                visible = badgeOf(3),
                shown = listOf(
                    badgeOf(3),
                    badgeOf(4),
                ),
            ),
            actual = emittedBadges.last(),
        )
    }

    @Test
    fun `GIVEN known badges WHEN observing THEN starts with no badge before reading them`() = runTest {
        // Given
        prepareScenario(
            shownChapterNumbers = listOf(3, 4),
            badgedChapterNumbers = listOf(3, 4),
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = ReadChapterStudyBadgesUiModel.NONE,
            actual = emittedBadges.first(),
        )
    }

    @Test
    fun `GIVEN neighbours with no badge WHEN the view goes back and forth THEN asks again the one that left`() =
        runTest {
            // Given
            prepareScenario(shownChapterNumbers = (1..7).toList())
            runCurrent()

            // When
            visibleChapter.value = genesisChapter(4)
            runCurrent()
            visibleChapter.value = genesisChapter(3)
            runCurrent()

            // Then
            assertEquals(
                // Chapter 1 left the window while chapter 4 was in view and came back; 2, 5 and 6 never left it or came once.
                expected = listOf(2, 1, 1, 1),
                actual = listOf(1, 2, 5, 6).map(::countRequestsFor),
            )
        }

    @Test
    fun `GIVEN a neighbour with nothing to tell WHEN more chapters load around it THEN does not ask for it again`() =
        runTest {
            // Given
            prepareScenario(shownChapterNumbers = listOf(3, 4))
            runCurrent()

            // When
            shownChapters.value = listOf(2, 3, 4, 5).map(::genesisChapter)
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = countRequestsFor(4),
            )
        }

    @Test
    fun `GIVEN a neighbour with nothing to tell WHEN the user logs in THEN asks for it again`() = runTest {
        // Given
        prepareScenario(shownChapterNumbers = listOf(3, 4))
        runCurrent()

        // When
        statusKey.value = LOGGED_IN_STATUS_KEY
        runCurrent()

        // Then
        assertEquals(
            expected = 2,
            actual = countRequestsFor(4),
        )
    }

    @Test
    fun `GIVEN a neighbour that got its badge from the prefetch WHEN a generation clears it THEN asks for it again`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(3, 4),
                onPrefetch = ::answerWithFreeBadge,
            )
            runCurrent()

            // When
            knownBadges.value = emptyMap()
            runCurrent()

            // Then
            assertEquals(
                expected = 2,
                actual = countRequestsFor(4),
            )
        }

    @Test
    fun `GIVEN a neighbour asked for again after a clear WHEN the chapter in view changes THEN asks no more`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(2, 3, 4),
                badgedChapterNumbers = listOf(2, 3, 4),
            )
            runCurrent()
            knownBadges.update { badges -> badges - genesisTarget(4) }
            runCurrent()

            // When
            visibleChapter.value = genesisChapter(2)
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = countRequestsFor(4),
            )
        }

    @Test
    fun `GIVEN neighbours with known badges WHEN observing THEN prefetches only the chapter in view`() = runTest {
        // Given
        prepareScenario(
            shownChapterNumbers = (1..5).toList(),
            badgedChapterNumbers = listOf(1, 2, 4, 5),
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(genesisTarget(3)),
            actual = prefetchedTargets,
        )
    }

    @Test
    fun `GIVEN the chapter in view listed with its neighbours WHEN nothing is known THEN asks for it only once`() =
        runTest {
            // Given
            prepareScenario(shownChapterNumbers = listOf(2, 3, 4))

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = countRequestsFor(3),
            )
        }

    @Test
    fun `GIVEN the chapter in view listed with its neighbours WHEN its badge is cleared THEN asks for it once more`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(2, 3, 4),
                badgedChapterNumbers = listOf(2, 3, 4),
            )
            runCurrent()

            // When
            knownBadges.update { badges -> badges - genesisTarget(3) }
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    genesisTarget(3),
                    genesisTarget(3),
                ),
                actual = prefetchedTargets,
            )
        }

    @Test
    fun `GIVEN a neighbour that becomes the chapter in view WHEN it still has no badge THEN asks for it again`() =
        runTest {
            // Given
            prepareScenario(shownChapterNumbers = listOf(3, 4))
            runCurrent()

            // When
            visibleChapter.value = genesisChapter(4)
            runCurrent()

            // Then
            assertEquals(
                expected = 2,
                actual = countRequestsFor(4),
            )
        }

    @Test
    fun `GIVEN seven listed chapters WHEN the middle one is in view THEN prefetches it and two on each side`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = (1..7).toList(),
                visibleChapterNumber = 4,
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = (2..6).map(::genesisTarget).toSet(),
                actual = prefetchedTargets.toSet(),
            )
        }

    @Test
    fun `GIVEN seven listed chapters WHEN the first one is in view THEN prefetches it and the two below`() = runTest {
        // Given
        prepareScenario(
            shownChapterNumbers = (1..7).toList(),
            visibleChapterNumber = 1,
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = (1..3).map(::genesisTarget).toSet(),
            actual = prefetchedTargets.toSet(),
        )
    }

    @Test
    fun `GIVEN seven listed chapters with badges WHEN the middle one is in view THEN lists only the badges near it`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = (1..7).toList(),
                visibleChapterNumber = 4,
                badgedChapterNumbers = (1..7).toList(),
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = (2..6).map(::badgeOf),
                actual = emittedBadges.last().shown,
            )
        }

    @Test
    fun `GIVEN the study beside the reader WHEN chapters are listed THEN prefetches nothing and shows no badge`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(2, 3, 4),
                badgedChapterNumbers = listOf(2),
                isBeside = true,
            )

            // When
            runCurrent()

            // Then
            assertTrue(prefetchedTargets.isEmpty())
            assertEquals(
                expected = ReadChapterStudyBadgesUiModel.NONE,
                actual = emittedBadges.last(),
            )
        }

    @Test
    fun `GIVEN the study moved beside the reader WHEN a generation clears the badges THEN asks for nothing more`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(2, 3, 4),
                badgedChapterNumbers = listOf(2, 3, 4),
            )
            runCurrent()
            isStudyBeside.value = true
            runCurrent()

            // When
            knownBadges.value = emptyMap()
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(genesisTarget(3)),
                actual = prefetchedTargets,
            )
            assertEquals(
                expected = ReadChapterStudyBadgesUiModel.NONE,
                actual = emittedBadges.last(),
            )
        }

    @Test
    fun `GIVEN no chapter in view yet WHEN chapters are listed THEN prefetches nothing`() = runTest {
        // Given
        prepareScenario(
            shownChapterNumbers = listOf(2, 3, 4),
            visibleChapterNumber = null,
        )

        // When
        runCurrent()

        // Then
        assertTrue(prefetchedTargets.isEmpty())
    }

    @Test
    fun `GIVEN vertical reading off WHEN its single chapter is in view THEN prefetches only that chapter`() = runTest {
        // Given
        prepareScenario(shownChapterNumbers = listOf(3))

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(genesisTarget(3)),
            actual = prefetchedTargets,
        )
    }

    @Test
    fun `GIVEN a chapter in view missing from the listed ones WHEN observing THEN prefetches only that chapter`() =
        runTest {
            // Given
            prepareScenario(shownChapterNumbers = listOf(5, 6))

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(genesisTarget(3)),
                actual = prefetchedTargets,
            )
        }

    @Test
    fun `GIVEN a neighbour whose request never answers WHEN another has a known badge THEN shows the known badge`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(3, 4, 5),
                badgedChapterNumbers = listOf(5),
                onPrefetch = { awaitCancellation() },
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(badgeOf(5)),
                actual = emittedBadges.last().shown,
            )
        }

    @Test
    fun `GIVEN a neighbour whose request is in flight WHEN another chapter loads below THEN still shows its badge`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = listOf(3, 4),
                onPrefetch = { target ->
                    delay(requestTime)
                    answerWithFreeBadge(target)
                },
            )
            runCurrent()

            // When
            shownChapters.value = listOf(3, 4, 5).map(::genesisChapter)
            advanceTimeBy(requestTime * 3)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    badgeOf(3),
                    badgeOf(4),
                    badgeOf(5),
                ),
                actual = emittedBadges.last().shown,
            )
        }

    @Test
    fun `GIVEN a neighbour whose request is in flight WHEN the chapter in view changes THEN still shows its badge`() =
        runTest {
            // Given
            prepareScenario(
                shownChapterNumbers = (1..7).toList(),
                onPrefetch = { target ->
                    delay(requestTime)
                    answerWithFreeBadge(target)
                },
            )
            runCurrent()

            // When
            visibleChapter.value = genesisChapter(4)
            advanceTimeBy(requestTime * 3)
            runCurrent()

            // Then
            assertEquals(
                expected = (2..6).map(::badgeOf),
                actual = emittedBadges.last().shown,
            )
        }

    private fun genesisChapter(chapterNumber: Int): ChapterLocationModel = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun genesisTarget(chapterNumber: Int): ChapterStudyTargetModel = ChapterStudyTargetModel(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun badgeOf(chapterNumber: Int): ReadChapterStudyBadgeUiModel = ReadChapterStudyBadgeUiModel(
        chapter = genesisChapter(chapterNumber),
        badge = freeBadge,
    )

    private fun countRequestsFor(chapterNumber: Int): Int =
        prefetchedTargets.count { it == genesisTarget(chapterNumber) }

    private fun answerWithFreeBadge(target: ChapterStudyTargetModel) {
        knownBadges.update { badges -> badges + (target to freeBadge) }
    }

    private fun TestScope.prepareScenario(
        shownChapterNumbers: List<Int>,
        visibleChapterNumber: Int? = 3,
        badgedChapterNumbers: List<Int> = emptyList(),
        isBeside: Boolean = false,
        onPrefetch: suspend (ChapterStudyTargetModel) -> Unit = {},
    ) {
        knownBadges = MutableStateFlow(badgedChapterNumbers.associate { genesisTarget(it) to freeBadge })
        statusKey = MutableStateFlow(null)
        isStudyBeside = MutableStateFlow(isBeside)
        visibleChapter = MutableStateFlow(visibleChapterNumber?.let(::genesisChapter))
        shownChapters = MutableStateFlow(shownChapterNumbers.map(::genesisChapter))
        val recordedTargets = mutableListOf<ChapterStudyTargetModel>()
        prefetchedTargets = recordedTargets
        val loader = ReadChapterStudyBadgeLoader(
            studyUseCases = ReadStudyUseCases(
                prefetchDayStudyQuota = { error("unused") },
                prefetchChapterStudyStatus = { target ->
                    recordedTargets += target
                    onPrefetch(target)
                },
                getChapterStudyAccess = { error("unused") },
                getChapterStudyQuota = { error("unused") },
                observeChapterStudyBadge = { target ->
                    combine(
                        statusKey,
                        knownBadges,
                    ) { key, badges -> key to badges[target] }
                        .distinctUntilChanged()
                        .map { (_, badge) -> badge }
                },
                pendingVerseFocusStore = PendingVerseFocusStore(),
                chapterStudyGenerationCoordinator = FakeChapterStudyGenerationCoordinator(),
                prepareRewardedUnlockOffer = { error("unused") },
                studyUnlockResultStore = StudyUnlockResultStore(),
                observeStudyPaneOpen = { error("unused") },
                setStudyPaneOpen = { error("unused") },
            ),
        )
        emittedBadges = mutableListOf<ReadChapterStudyBadgesUiModel>().also { collected ->
            backgroundScope.launch {
                loader
                    .observe(
                        isStudyBeside = isStudyBeside,
                        visibleChapter = visibleChapter,
                        shownChapters = shownChapters,
                    ).collect { badges -> collected += badges }
            }
        }
    }

    private companion object {
        const val LOGGED_IN_STATUS_KEY = "user-1"
    }
}
