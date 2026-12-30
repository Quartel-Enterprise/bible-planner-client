package com.quare.bibleplanner.core.chapterlistening.data.service

import android.app.Application
import android.app.Notification
import android.content.Intent
import android.view.KeyEvent
import androidx.media3.exoplayer.ExoPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import org.junit.runner.RunWith
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

// Why: up to Android 11 the system keeps the service as the receiver of the media buttons after the process dies.
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [30],
    application = Application::class,
)
internal class ChapterListeningServiceTest {
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var player: ListeningPlayer
    private lateinit var controller: ServiceController<ChapterListeningService>

    @BeforeTest
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        exoPlayer = createListeningExoPlayer(context)
        player = ListeningPlayer(
            events = ListeningPlayerEvents(),
            exoPlayer = exoPlayer,
        )
        startKoin { modules(module { single { player } }) }
    }

    @AfterTest
    fun tearDown() {
        controller.destroy()
        exoPlayer.release()
        stopKoin()
    }

    @Test
    fun `GIVEN nothing to play WHEN a media button starts the service THEN goes to the foreground and stops`() {
        // When
        startService()

        // Then
        val service = shadowOf(controller.get())
        assertTrue(service.lastForegroundNotificationId != 0)
        assertTrue(service.isForegroundStopped)
        assertTrue(service.isStoppedBySelf)
        assertEquals(
            expected = START_ID,
            actual = service.stopSelfId,
        )
    }

    @Test
    fun `GIVEN a chapter to play WHEN a media button starts the service THEN keeps running`() {
        // Given
        player.show(createNowPlaying())

        // When
        startService()

        // Then
        val service = shadowOf(controller.get())
        assertTrue(service.lastForegroundNotificationId != 0)
        assertFalse(service.isForegroundStopped)
        assertFalse(service.isStoppedBySelf)
    }

    @Test
    fun `GIVEN nothing to play WHEN a key sends its press and its release THEN stops for the last start`() {
        // Given
        startService()

        // When
        controller.startCommand(
            0,
            RELEASE_START_ID,
        )

        // Then
        assertEquals(
            expected = RELEASE_START_ID,
            actual = shadowOf(controller.get()).stopSelfId,
        )
    }

    @Test
    fun `GIVEN a chapter closed after playing WHEN a media button starts the service THEN stops from the foreground`() {
        // Given
        player.show(createNowPlaying())
        player.show(null)

        // When
        startService()

        // Then
        val service = shadowOf(controller.get())
        assertTrue(service.lastForegroundNotificationId != 0)
        assertTrue(service.isForegroundStopped)
        assertTrue(service.isStoppedBySelf)
    }

    @Test
    fun `GIVEN nothing to play WHEN a start other than a media button reaches the service THEN keeps running`() {
        // When
        startService(intent = Intent())

        // Then
        assertFalse(shadowOf(controller.get()).isStoppedBySelf)
    }

    @Test
    fun `GIVEN an extended notification WHEN a chapter plays THEN hands over its title and notification`() {
        // Given
        val extension = bindExtension()
        player.show(createNowPlaying())

        // When
        startService()

        // Then
        assertEquals(setOf("Genesis 1"), extension.titles.toSet())
        assertEquals(
            setOf(shadowOf(controller.get()).lastForegroundNotificationId),
            extension.notificationIds.toSet(),
        )
        assertEquals(
            RecordingServiceExtension.CATEGORY,
            shadowOf(controller.get()).lastForegroundNotification.category,
        )
        assertTrue(isNotificationOngoing())
    }

    @Test
    fun `GIVEN an extended notification WHEN the chapter is paused THEN leaves it as it is`() {
        // Given
        val extension = bindExtension()
        player.show(createNowPlaying().copy(isPlaying = false))

        // When
        startService()

        // Then
        assertTrue(extension.titles.isEmpty())
    }

    @Test
    fun `GIVEN no extension WHEN a chapter plays THEN the notification stays as Media3 makes it`() {
        // Given
        player.show(createNowPlaying())

        // When
        startService()

        // Then
        assertFalse(isNotificationOngoing())
    }

    private fun isNotificationOngoing(): Boolean =
        shadowOf(controller.get()).lastForegroundNotification.flags and Notification.FLAG_ONGOING_EVENT != 0

    private fun bindExtension(): RecordingServiceExtension = RecordingServiceExtension(
        RuntimeEnvironment.getApplication(),
    ).also { extension -> loadKoinModules(module { single<ListeningServiceExtension> { extension } }) }

    private fun createNowPlaying(): NowPlayingModel = NowPlayingModel(
        chapterTitle = "Genesis 1",
        subtitle = "ACF",
        verseNumber = 1,
        artwork = null,
        navigation = NowPlayingNavigationModel.Tracks,
        time = ListeningTimeModel(
            elapsed = 2.seconds,
            total = 30.seconds,
        ),
        isAudioLoaded = false,
        isPlaying = true,
    )

    private fun createMediaButtonIntent(): Intent = Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(
        Intent.EXTRA_KEY_EVENT,
        KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY),
    )

    private fun startService(intent: Intent = createMediaButtonIntent()) {
        controller = Robolectric.buildService(
            ChapterListeningService::class.java,
            intent,
        )
        controller.create().startCommand(
            0,
            START_ID,
        )
        ShadowLooper.idleMainLooper()
    }

    private companion object {
        const val START_ID = 1
        const val RELEASE_START_ID = 2
    }
}
