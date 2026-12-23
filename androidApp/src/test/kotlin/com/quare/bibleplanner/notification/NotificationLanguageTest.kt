package com.quare.bibleplanner.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import com.quare.bibleplanner.di.androidAppModule
import com.quare.bibleplanner.di.androidModule
import com.quare.bibleplanner.feature.applanguage.presentation.utils.applyAppLanguageLocale
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * Why: the notifications come from the graph the app starts, with the Application as its context and no activity
 * open, as when WorkManager starts the process for a download or a paired watch does. The phone is in English.
 */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS",
)
internal class NotificationLanguageTest {
    private val defaultLocale = Locale.getDefault()
    private lateinit var context: Application
    private lateinit var koin: Koin

    @AfterTest
    fun tearDown() {
        // Why: a scenario that fails to start must report its own failure.
        if (::koin.isInitialized) koin.close()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `GIVEN an app language other than the one of the phone WHEN a Bible is downloaded THEN is told in it`() =
        runTest {
            // Given
            prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            completeBibleDownload()

            // Then
            assertEquals(
                expected = listOf("NVI pronta!", "Bíblia baixada com sucesso."),
                actual = getShownTexts(),
            )
            assertEquals(
                expected = listOf("Downloads de Bíblias"),
                actual = getChannelNames(),
            )
        }

    @Test
    fun `GIVEN a notification already shown WHEN the app language changes THEN the next one follows it`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)
        completeBibleDownload()

        // When
        context.applyAppLanguageLocale(Language.SPANISH)
        completeBibleDownload()

        // Then
        assertEquals(
            expected = listOf("¡NVI lista!", "Biblia descargada correctamente."),
            actual = getShownTexts(),
        )
        assertEquals(
            expected = listOf("Descargas de Biblias"),
            actual = getChannelNames(),
        )
    }

    @Test
    fun `GIVEN no language chosen in the app WHEN a Bible is downloaded THEN is told in the one of the phone`() =
        runTest {
            // Given
            prepareScenario(appLanguage = null)

            // When
            completeBibleDownload()

            // Then
            assertEquals(
                expected = listOf("NVI ready!", "Bible downloaded successfully."),
                actual = getShownTexts(),
            )
            assertEquals(
                expected = listOf("Bible downloads"),
                actual = getChannelNames(),
            )
        }

    @Test
    fun `GIVEN notifications denied WHEN a Bible is downloaded THEN only its channel is created`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.PORTUGUESE_BRAZIL,
            canNotify = false,
        )

        // When
        completeBibleDownload()

        // Then
        assertEquals(
            expected = 0,
            actual = getNotificationManager().activeNotifications.size,
        )
        assertEquals(
            expected = listOf("Downloads de Bíblias"),
            actual = getChannelNames(),
        )
    }

    @Test
    fun `GIVEN an app language other than the one of the phone WHEN an episode downloads THEN is told in it`() {
        // Given
        prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)

        // When
        val notification = showEpisodeDownload()

        // Then
        assertEquals(
            expected = listOf("Baixando episódio", "Baixando… 42%"),
            actual = notification.getTexts(),
        )
        assertEquals(
            expected = listOf("Downloads de episódios"),
            actual = getChannelNames(),
        )
    }

    @Test
    fun `GIVEN an episode downloading WHEN the app language changes THEN its next notification follows it`() {
        // Given
        prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)
        showEpisodeDownload()

        // When
        context.applyAppLanguageLocale(Language.SPANISH)
        val notification = showEpisodeDownload()

        // Then
        assertEquals(
            expected = listOf("Descargando episodio", "Descargando… 42%"),
            actual = notification.getTexts(),
        )
        assertEquals(
            expected = listOf("Descargas de episodios"),
            actual = getChannelNames(),
        )
    }

    @Test
    fun `GIVEN a process still in the language of the phone WHEN a watch connects THEN is told in the app one`() {
        // Given
        prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)
        Locale.setDefault(Locale.US)

        // When
        koin.get<WatchConnectedNotifier>().notify("Pixel Watch")

        // Then
        assertEquals(
            expected = listOf("Pixel Watch conectado à sua conta", "Seu plano de leitura já aparece no relógio."),
            actual = getShownTexts(),
        )
        assertEquals(
            expected = listOf("Relógio"),
            actual = getChannelNames(),
        )
    }

    private suspend fun completeBibleDownload() {
        koin.get<BibleVersionDownloadNotifier>().showComplete(
            versionId = "nvi",
            versionName = "NVI",
        )
    }

    private fun showEpisodeDownload(): Notification = koin
        .get<AndroidEpisodeDownloadNotifier>()
        .buildForegroundInfo(
            workId = "work",
            progress = 0.42f,
        ).notification

    private fun getNotificationManager(): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun getShownTexts(): List<String?> = getNotificationManager()
        .activeNotifications
        .single()
        .notification
        .getTexts()

    private fun Notification.getTexts(): List<String?> =
        listOf(Notification.EXTRA_TITLE, Notification.EXTRA_TEXT).map { key -> extras.getCharSequence(key)?.toString() }

    private fun getChannelNames(): List<String> =
        getNotificationManager().notificationChannels.map { channel -> channel.name.toString() }

    private fun prepareScenario(
        appLanguage: Language?,
        canNotify: Boolean = true,
    ) {
        context = RuntimeEnvironment.getApplication()
        if (canNotify) shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        appLanguage?.let(context::applyAppLanguageLocale)
        koin = koinApplication {
            androidContext(context)
            modules(androidModule, androidAppModule)
        }.koin
    }
}
