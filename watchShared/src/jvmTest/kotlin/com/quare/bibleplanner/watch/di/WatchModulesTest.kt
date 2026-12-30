package com.quare.bibleplanner.watch.di

import androidx.room3.RoomDatabase
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.watch.domain.audio.KeepWatchAwake
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterPresenter
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectPresenter
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListPresenter
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerPresenter
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesPresenter
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceTimelinePresenter
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningPresenter
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingPresenter
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderPresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionPresenter
import io.github.jan.supabase.functions.Functions
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.io.files.Path
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.module.flatten
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.reflect.KClass
import kotlin.reflect.full.primaryConstructor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration

internal class WatchModulesTest {
    // What watchPlatformModule binds and the JVM's modules don't.
    private val watchPlatformTypes: List<KClass<*>> = listOf(
        KeepWatchAwake::class,
        LanguageProvider::class,
        OpenOnPhone::class,
        RequestPhoneApproval::class,
        RoomDatabase.Builder::class,
        WatchAudioOutput::class,
    )

    // The watch only streams the episodes, so nothing in it asks for the coordinator of their downloads.
    private val phoneOnlyTypes: List<KClass<*>> = listOf(EpisodeDownloadKeeper::class)

    // The arguments the definitions write in line.
    private val inlineTypes: List<KClass<*>> = listOf(
        Boolean::class,
        Functions.Config::class,
        Duration::class,
        HttpClientEngine::class,
        CoroutineDispatcher::class,
        CoroutineScope::class,
        Path::class,
    )

    // The screen showing a presenter hands it the day, the book, and the number of a chapter or an episode.
    private val presenterParameterTypes: List<KClass<*>> = listOf(
        BookId::class,
        Int::class,
        PlanDayLocationModel::class,
    )

    @Test
    fun `GIVEN the watch koin graph WHEN verifying it THEN every dependency has a definition`() {
        // Given
        val graph = module { includes(watchModules) }

        // When
        val verification = runCatching {
            graph.verify(
                extraTypes = watchPlatformTypes + phoneOnlyTypes + inlineTypes + presenterParameterTypes,
            )
        }

        // Then
        verification.getOrThrow()
    }

    // Koin's own check skips them: it only reads public constructors, and theirs are internal.
    @OptIn(KoinInternalApi::class)
    @Test
    fun `GIVEN the presenters of the watch screens WHEN reading what they ask for THEN every type has a definition`() {
        // Given
        val presenters = listOf(
            WatchTodayPresenter::class,
            WatchReaderPresenter::class,
            WatchConnectPresenter::class,
            WatchDayPresenter::class,
            WatchDayCompletePresenter::class,
            WatchListeningPresenter::class,
            WatchEpisodesPresenter::class,
            WatchEpisodeListPresenter::class,
            WatchEpisodePlayerPresenter::class,
            WatchChapterPresenter::class,
            WatchBibleVersionPresenter::class,
            WatchGlancePresenter::class,
            WatchNowPlayingPresenter::class,
            WatchGlanceTimelinePresenter::class,
        )
        val definedTypes = flatten(watchModules)
            .flatMap { module -> module.mappings.values }
            .flatMap { factory -> factory.beanDefinition.secondaryTypes + factory.beanDefinition.primaryType }
        val knownTypes = definedTypes + watchPlatformTypes + inlineTypes + presenterParameterTypes

        // When
        val missingTypes = presenters
            .flatMap { presenter -> requireNotNull(presenter.primaryConstructor).parameters }
            .map { parameter -> parameter.type.classifier }
            .filterNot { type -> type in knownTypes }

        // Then
        assertEquals(
            expected = emptyList(),
            actual = missingTypes,
        )
    }
}
