@file:OptIn(KoinInternalApi::class)

package com.quare.bibleplanner.core.provider.koin

import androidx.room3.RoomDatabase
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.RenameDeviceNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.provider.language.di.jvmLanguageProviderModule
import com.quare.bibleplanner.core.provider.language.di.languageProviderModule
import com.quare.bibleplanner.feature.applanguage.di.jvmAppLanguageModule
import com.quare.bibleplanner.feature.bibleversion.domain.InProcessBibleVersionDownloader
import com.quare.bibleplanner.feature.login.di.jvmLoginModule
import io.github.jan.supabase.functions.Functions
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.io.files.Path
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.module.flatten
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.TypeQualifier
import org.koin.dsl.module
import org.koin.test.verify.verify
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration

internal class CommonKoinGraphTest {
    private val desktopModules = CommonKoinUtils.modules + listOf(
        jvmAppLanguageModule,
        jvmLanguageProviderModule,
        jvmLoginModule,
        languageProviderModule,
    )
    private val hostProvidedTypes: List<KClass<*>> = listOf(
        RoomDatabase.Builder::class,
        BibleVersionDownloadNotifier::class,
        InProcessBibleVersionDownloader::class,
        BibleVersionDownloaderFacade::class,
    )
    private val inlineArgumentTypes: List<KClass<*>> = listOf(
        Boolean::class,
        Functions.Config::class,
        Duration::class,
        HttpClientEngine::class,
        CoroutineDispatcher::class,
        CoroutineScope::class,
        Path::class,
    )
    private val navigationParameterTypes: List<KClass<*>> = listOf(
        AddNotesFreeWarningNavRoute::class,
        BookDetailsNavRoute::class,
        BookFinaleNavRoute::class,
        ChapterStudyNavRoute::class,
        ChatNavRoute::class,
        CropPhotoNavRoute::class,
        DayNavRoute::class,
        DayReadingCompleteNavRoute::class,
        DayStudyNavRoute::class,
        DeleteHighlightColorNavRoute::class,
        DeleteNotesRoute::class,
        DeleteVersionNavRoute::class,
        EpisodePlayerNavRoute::class,
        EpisodeSeriesNavRoute::class,
        InAppUpdateNavRoute::class,
        LegalDocumentNavRoute::class,
        LoginNavRoute::class,
        LoginWarningNavRoute::class,
        PlanDayLocationModel::class,
        PaymentFailedNavRoute::class,
        PaywallNavRoute::class,
        PaywallTeaserNavRoute::class,
        ReadNavRoute::class,
        RenameDeviceNavRoute::class,
        ShareVerseNavRoute::class,
        StudyUnlockNavRoute::class,
        VerseNoteNavRoute::class,
    )

    @Test
    fun `GIVEN the desktop koin graph WHEN verifying it THEN every dependency has a definition`() {
        // Given
        val desktopGraph = module { includes(desktopModules) }

        // When
        val verification = runCatching {
            desktopGraph.verify(extraTypes = hostProvidedTypes + navigationParameterTypes + inlineArgumentTypes)
        }

        // Then
        verification.getOrThrow()
    }

    // Why: Koin on the web keys a type by its simple name, so the later of two such bindings takes the other's place.
    @Test
    fun `GIVEN the koin bound types WHEN keying them as the web does THEN no two share a key`() {
        // Given
        val definitions = flatten(desktopModules).flatMap { it.mappings.values }.map { it.beanDefinition }

        // When
        val collisions = definitions
            .flatMap { definition ->
                (definition.secondaryTypes + definition.primaryType).map { type ->
                    val key = Triple(
                        first = type.simpleName,
                        second = definition.qualifier?.toWebValue(),
                        third = definition.scopeQualifier.toWebValue(),
                    )
                    key to type.qualifiedName
                }
            }.findCollisions()

        // Then
        assertEquals(
            expected = emptyMap(),
            actual = collisions,
            message = "Koin can't tell these apart on the web: rename one of each pair",
        )
    }

    // Why: on the web a type qualifier's value is the type's simple name too, as in named<Mode>() or scope<Host>.
    private fun Qualifier.toWebValue(): String? = if (this is TypeQualifier) type.simpleName else value
}
