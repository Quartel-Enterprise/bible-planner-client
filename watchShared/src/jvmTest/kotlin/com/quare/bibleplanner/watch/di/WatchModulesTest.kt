package com.quare.bibleplanner.watch.di

import androidx.room3.RoomDatabase
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watch.domain.usecase.RequestPhoneApproval
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleStaleWatchSync
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import io.github.jan.supabase.functions.Functions
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.io.files.Path
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.time.Duration

internal class WatchModulesTest {
    // What watchPlatformModule binds and the JVM's modules don't.
    private val watchPlatformTypes: List<KClass<*>> = listOf(
        LanguageProvider::class,
        RoomDatabase.Builder::class,
        WatchAudioOutput::class,
    )

    // What the screens still to come bind: nothing builds the presenters that take them until then.
    private val upcomingTypes: List<KClass<*>> = listOf(
        OpenOnPhone::class,
        RequestPhoneApproval::class,
        ScheduleStaleWatchSync::class,
        ScheduleWatchSync::class,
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
        PlanDayLocationModel::class,
    )

    @Test
    fun `GIVEN the watch koin graph WHEN verifying it THEN every dependency has a definition`() {
        // Given
        val graph = module { includes(watchModules) }

        // When
        val verification = runCatching {
            graph.verify(extraTypes = watchPlatformTypes + upcomingTypes + phoneOnlyTypes + inlineTypes)
        }

        // Then
        verification.getOrThrow()
    }
}
