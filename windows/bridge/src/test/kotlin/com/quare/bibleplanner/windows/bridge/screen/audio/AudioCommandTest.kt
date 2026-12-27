package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AudioCommandTest {
    @Test
    fun `GIVEN every command WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val commands = listOf(
            AudioCommand.Play(
                playbackId = 3,
                take = 7,
                file = "C:\\audio\\gen-1.mp3",
                url = null,
                position = 1500,
                speed = 1.25f,
            ),
            AudioCommand.Play(
                playbackId = 4,
                take = 8,
                file = null,
                url = "https://example.com/audio.m4a?grant=a",
                position = 0,
                speed = 1f,
            ),
            AudioCommand.Seek(
                take = 9,
                position = 2500,
            ),
            AudioCommand.SetSpeed(
                take = 10,
                speed = 1.5f,
            ),
            AudioCommand.Pause(take = 11),
            AudioCommand.Release,
            AudioCommand.Show(
                title = "Genesis 1",
                subtitle = "NVI",
                artworkUrl = "https://example.com/cover.webp",
                artworkKey = "cover",
                canSkip = true,
                elapsed = 5000,
                total = 60000,
                isLoaded = true,
                isPlaying = false,
            ),
            AudioCommand.Hide,
        )

        // When
        val lines = commands.map { command -> Json.encodeToString(AudioCommand.serializer(), command) }

        // Then
        assertEquals(readContractLines("audio-commands.jsonl"), lines)
    }
}
