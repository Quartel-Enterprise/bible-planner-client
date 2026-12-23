package com.quare.bibleplanner.watch.di

import androidx.room3.RoomDatabase
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import io.github.jan.supabase.functions.Functions
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
    )

    // The arguments the definitions write in line.
    private val inlineTypes: List<KClass<*>> = listOf(
        Boolean::class,
        Functions.Config::class,
        Duration::class,
        HttpClientEngine::class,
        CoroutineDispatcher::class,
        CoroutineScope::class,
    )

    // The screen showing a presenter hands it the day.
    private val presenterParameterTypes: List<KClass<*>> = listOf(PlanDayLocationModel::class)

    @Test
    fun `GIVEN the watch koin graph WHEN verifying it THEN every dependency has a definition`() {
        // Given
        val graph = module { includes(watchModules) }

        // When
        val verification = runCatching {
            graph.verify(extraTypes = watchPlatformTypes + inlineTypes + presenterParameterTypes)
        }

        // Then
        verification.getOrThrow()
    }
}
