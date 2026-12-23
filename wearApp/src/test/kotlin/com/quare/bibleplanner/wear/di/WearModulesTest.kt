package com.quare.bibleplanner.wear.di

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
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

internal class WearModulesTest {
    // What Koin can't see: the application's Context, and the arguments the definitions write in line.
    private val externalTypes: List<KClass<*>> = listOf(
        Context::class,
        Boolean::class,
        Functions.Config::class,
        Duration::class,
        HttpClientEngine::class,
        CoroutineDispatcher::class,
        CoroutineScope::class,
        Path::class,
    )

    // The watch only streams the episodes, so nothing in it asks for the coordinator of their downloads.
    private val phoneOnlyTypes: List<KClass<*>> = listOf(EpisodeDownloadKeeper::class)

    // The screen showing a presenter hands it the day or the episode, and its ViewModel the function that builds it.
    private val presenterParameterTypes: List<KClass<*>> = listOf(
        PlanDayLocationModel::class,
        BookId::class,
        Int::class,
        Function1::class,
    )

    // Firebase builds these itself, through getInstance: Koin only sees constructors with obfuscated types.
    private val firebaseConstructorTypes: List<KClass<*>> = listOf(FirebaseAnalytics::class.java)
        .flatMap { firebaseClass -> firebaseClass.constructors.toList() }
        .flatMap { constructor -> constructor.parameterTypes.toList() }
        .map { type -> type.kotlin }

    @Test
    fun `GIVEN the watch koin graph WHEN verifying it THEN every dependency has a definition`() {
        // Given
        val graph = module { includes(wearModules) }

        // When
        val verification = runCatching {
            graph.verify(
                extraTypes = externalTypes + phoneOnlyTypes + presenterParameterTypes + firebaseConstructorTypes,
            )
        }

        // Then
        verification.getOrThrow()
    }
}
