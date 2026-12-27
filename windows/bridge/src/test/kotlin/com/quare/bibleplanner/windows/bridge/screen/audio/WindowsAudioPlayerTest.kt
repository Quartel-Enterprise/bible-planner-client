package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
internal class WindowsAudioPlayerTest {
    private val file = ListeningAudioSource.File("C:\\audio\\gen-1.mp3")
    private val stream = ListeningAudioSource.Stream("https://example.com/audio.m4a?grant=a")
    private val timeSource = TestTimeSource()
    private val commands = mutableListOf<AudioCommand>()
    private lateinit var player: WindowsAudioPlayer

    @Test
    fun `GIVEN a new player WHEN asking what it plays THEN plays files and streams from zero`() = runTest {
        // Given
        prepareScenario()

        // When
        val support = player.isSupported to player.supportsStreaming

        // Then
        assertEquals((true to true) to Duration.ZERO, support to player.position)
    }

    @Test
    fun `GIVEN a file WHEN playing it THEN sends its path and no url`() = runTest {
        // Given
        prepareScenario()

        // When
        player.play(
            source = file,
            position = 1500.milliseconds,
            speed = 1.25f,
            playbackId = 3,
        )

        // Then
        assertEquals(
            listOf<AudioCommand>(
                AudioCommand.Play(
                    playbackId = 3,
                    take = 1,
                    file = "C:\\audio\\gen-1.mp3",
                    url = null,
                    position = 1500,
                    speed = 1.25f,
                ),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a stream WHEN playing it THEN sends its url and no path`() = runTest {
        // Given
        prepareScenario()

        // When
        player.play(
            source = stream,
            position = Duration.ZERO,
            speed = 1f,
            playbackId = 4,
        )

        // Then
        assertEquals(
            listOf<AudioCommand>(
                AudioCommand.Play(
                    playbackId = 4,
                    take = 1,
                    file = null,
                    url = "https://example.com/audio.m4a?grant=a",
                    position = 0,
                    speed = 1f,
                ),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a playing file WHEN seeking and changing the speed and pausing THEN each sends a new take`() = runTest {
        // Given
        prepareScenario()
        play()

        // When
        player.seekTo(2500.milliseconds)
        player.setSpeed(1.5f)
        player.pause()

        // Then
        assertEquals(
            listOf(
                AudioCommand.Seek(
                    take = 2,
                    position = 2500,
                ),
                AudioCommand.SetSpeed(
                    take = 3,
                    speed = 1.5f,
                ),
                AudioCommand.Pause(take = 4),
            ),
            commands.drop(1),
        )
    }

    @Test
    fun `GIVEN a released player WHEN playing again THEN the release counted as a take`() = runTest {
        // Given
        prepareScenario()
        play()
        player.release()

        // When
        play()

        // Then
        assertEquals(listOf(1, 3), commands.filterIsInstance<AudioCommand.Play>().map { command -> command.take })
    }

    @Test
    fun `GIVEN no report yet WHEN time passes after playing THEN stands at the asked position`() = runTest {
        // Given
        prepareScenario()
        play(position = 10.seconds)

        // When
        timeSource += 500.milliseconds

        // Then
        assertEquals(10.seconds, player.position)
    }

    @Test
    fun `GIVEN an advancing report WHEN time passes THEN adds it to the reported position`() = runTest {
        // Given
        prepareScenario()
        play()
        report(
            take = 1,
            position = 2.seconds,
        )

        // When
        timeSource += 300.milliseconds

        // Then
        assertEquals(2300.milliseconds, player.position)
    }

    @Test
    fun `GIVEN a doubled speed WHEN time passes THEN adds twice that time`() = runTest {
        // Given
        prepareScenario()
        play(speed = 2f)
        report(
            take = 1,
            position = 2.seconds,
        )

        // When
        timeSource += 300.milliseconds

        // Then
        assertEquals(2600.milliseconds, player.position)
    }

    @Test
    fun `GIVEN a report that does not advance WHEN time passes THEN stands at the reported position`() = runTest {
        // Given
        prepareScenario()
        play()
        report(
            take = 1,
            position = 2.seconds,
            isAdvancing = false,
        )

        // When
        timeSource += 300.milliseconds

        // Then
        assertEquals(2.seconds, player.position)
    }

    @Test
    fun `GIVEN an app that stopped reporting WHEN a minute passes THEN goes on for one second only`() = runTest {
        // Given
        prepareScenario()
        play()
        report(
            take = 1,
            position = 2.seconds,
        )

        // When
        timeSource += 1.minutes

        // Then
        assertEquals(3.seconds, player.position)
    }

    @Test
    fun `GIVEN an app that went silent WHEN it reports again THEN follows the new report`() = runTest {
        // Given
        prepareScenario()
        play()
        report(
            take = 1,
            position = 2.seconds,
        )
        timeSource += 1.minutes

        // When
        report(
            take = 1,
            position = 5.seconds,
        )
        timeSource += 200.milliseconds

        // Then
        assertEquals(5200.milliseconds, player.position)
    }

    @Test
    fun `GIVEN a seek WHEN a report of the take before it arrives THEN stays where it was asked to go`() = runTest {
        // Given
        prepareScenario()
        play()
        player.seekTo(30.seconds)

        // When
        report(
            take = 1,
            position = 2.seconds,
        )
        timeSource += 300.milliseconds

        // Then
        assertEquals(30.seconds, player.position)
    }

    @Test
    fun `GIVEN an advancing voice WHEN seeking THEN stands at the new position until its report`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()

        // When
        player.seekTo(30.seconds)
        timeSource += 300.milliseconds

        // Then
        assertEquals(30.seconds, player.position)
    }

    @Test
    fun `GIVEN an advancing voice WHEN changing the speed THEN keeps the place it reached`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()

        // When
        player.setSpeed(2f)
        timeSource += 300.milliseconds

        // Then
        assertEquals(2400.milliseconds, player.position)
    }

    @Test
    fun `GIVEN a changed speed WHEN its report arrives THEN goes on at the new speed`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()
        player.setSpeed(2f)

        // When
        report(
            take = 2,
            position = 2400.milliseconds,
        )
        timeSource += 300.milliseconds

        // Then
        assertEquals(3.seconds, player.position)
    }

    @Test
    fun `GIVEN an advancing voice WHEN setting the speed it has THEN sends nothing and goes on`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()

        // When
        player.setSpeed(1f)
        timeSource += 100.milliseconds

        // Then
        assertEquals(1 to 2500.milliseconds, commands.size to player.position)
    }

    @Test
    fun `GIVEN an advancing voice WHEN pausing THEN keeps the place it reached`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()

        // When
        player.pause()
        timeSource += 300.milliseconds

        // Then
        assertEquals(2400.milliseconds, player.position)
    }

    @Test
    fun `GIVEN a paused voice WHEN a report from before the pause arrives THEN keeps its place`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()
        player.pause()

        // When
        report(
            take = 1,
            position = 2350.milliseconds,
        )
        timeSource += 300.milliseconds

        // Then
        assertEquals(2400.milliseconds, player.position)
    }

    @Test
    fun `GIVEN an advancing voice WHEN releasing THEN asks the app to release and goes back to zero`() = runTest {
        // Given
        prepareScenario()
        playAndAdvance()

        // When
        player.release()
        timeSource += 300.milliseconds

        // Then
        assertEquals(AudioCommand.Release to Duration.ZERO, commands.last() to player.position)
    }

    @Test
    fun `GIVEN a released player WHEN seeking THEN asks for nothing and stays at zero`() = runTest {
        // Given
        prepareScenario()
        play()
        player.release()

        // When
        player.seekTo(30.seconds)

        // Then
        assertEquals(AudioCommand.Release to Duration.ZERO, commands.last() to player.position)
    }

    @Test
    fun `GIVEN a released player WHEN a late report arrives THEN stays at zero`() = runTest {
        // Given
        prepareScenario()
        play()
        player.release()

        // When
        report(
            take = 1,
            position = 2.seconds,
        )

        // Then
        assertEquals(Duration.ZERO, player.position)
    }

    @Test
    fun `GIVEN an ended report WHEN getting it THEN emits it with its playback id`() = runTest {
        // Given
        prepareScenario()
        val event = AudioEvent.Ended(playbackId = 3)

        // When
        player.onEnded(event)

        // Then
        assertEquals(ChapterAudioPlayerEvent.Ended(playbackId = 3), player.events.first())
    }

    @Test
    fun `GIVEN a failed report WHEN getting it THEN emits it with its playback id and its reason`() = runTest {
        // Given
        prepareScenario()
        val reasons = listOf(true, false)

        // When
        val emitted = reasons.map { isFileUnreadable ->
            player.onFailed(
                AudioEvent.Failed(
                    playbackId = 3,
                    isFileUnreadable = isFileUnreadable,
                ),
            )
            player.events.first()
        }

        // Then
        assertEquals(
            reasons.map { isFileUnreadable ->
                ChapterAudioPlayerEvent.Failed(
                    playbackId = 3,
                    isFileUnreadable = isFileUnreadable,
                )
            },
            emitted,
        )
    }

    private fun play(
        position: Duration = Duration.ZERO,
        speed: Float = 1f,
    ) {
        player.play(
            source = file,
            position = position,
            speed = speed,
            playbackId = 3,
        )
    }

    // Leaves the voice at 2.4 seconds, 400 milliseconds after its report
    private fun playAndAdvance() {
        play()
        report(
            take = 1,
            position = 2.seconds,
        )
        timeSource += 400.milliseconds
    }

    private fun report(
        take: Int,
        position: Duration,
        isAdvancing: Boolean = true,
    ) {
        player.onPosition(
            AudioEvent.Position(
                take = take,
                position = position.inWholeMilliseconds,
                isAdvancing = isAdvancing,
            ),
        )
    }

    private fun TestScope.prepareScenario() {
        val queue = AudioCommandQueue()
        player = WindowsAudioPlayer(
            queue = queue,
            timeSource = timeSource,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { queue.commands.toList(commands) }
    }
}
