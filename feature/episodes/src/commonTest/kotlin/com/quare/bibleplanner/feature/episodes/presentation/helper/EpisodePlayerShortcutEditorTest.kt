package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutRefusal
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodePlayerShortcutEditorTest {
    private lateinit var editor: EpisodePlayerShortcutEditor
    private lateinit var savedKeys: MutableStateFlow<Map<String, List<String>>>
    private lateinit var savedWrites: MutableList<Map<String, List<String>>>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    // Why: a read of the saved keys waits for it, as one of the device's storage does.
    private lateinit var readGate: CompletableDeferred<Unit>

    @Test
    fun `GIVEN no edit WHEN clicking a key THEN edits that key without a refusal`() = runTest {
        // Given
        prepareScenario()

        // When
        clickKey(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            key = "k",
        )

        // Then
        assertEquals(
            edit(
                shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                key = "k",
            ),
            editor.edit.value,
        )
    }

    @Test
    fun `GIVEN a refused key WHEN clicking the key of another shortcut THEN edits that one without the refusal`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            pressKey(null)

            // When
            clickKey(
                shortcut = EpisodePlayerShortcut.SUBTITLES,
                key = "c",
            )

            // Then
            assertEquals(
                edit(
                    shortcut = EpisodePlayerShortcut.SUBTITLES,
                    key = "c",
                ),
                editor.edit.value,
            )
        }

    @Test
    fun `GIVEN no edit WHEN clicking the keys of the fixed shortcuts THEN edits none`() = runTest {
        // Given
        prepareScenario()
        val fixedShortcuts = listOf(
            EpisodePlayerShortcut.SEEK_TO_PERCENT,
            EpisodePlayerShortcut.VOLUME_UP,
            EpisodePlayerShortcut.VOLUME_DOWN,
            EpisodePlayerShortcut.SHORTCUTS_LIST,
        )

        // When
        val edits = fixedShortcuts.map { shortcut ->
            clickKey(
                shortcut = shortcut,
                key = shortcut.defaultKeys.first(),
            )
            editor.edit.value
        }

        // Then
        assertEquals(listOf(null, null, null, null), edits)
    }

    @Test
    fun `GIVEN a key being changed WHEN pressing a free key THEN saves only that change and ends the edit`() = runTest {
        // Given
        prepareScenario()
        clickKey(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            key = "space",
        )

        // When
        pressKey("x")

        // Then
        assertEquals(mapOf("play_pause" to listOf("x", "k")), savedKeys.value)
        assertNull(editor.edit.value)
        assertEquals(
            listOf(
                changed(
                    shortcut = "play_pause",
                    isReplacement = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no edit WHEN pressing a key THEN saves and tracks nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        pressKey("x")

        // Then
        assertNothingChanged()
    }

    @Test
    fun `GIVEN a key being changed WHEN pressing it again THEN ends the edit without changing anything`() = runTest {
        // Given
        prepareScenario()
        clickKey(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            key = "space",
        )

        // When
        pressKey("space")

        // Then
        assertNothingChanged()
    }

    @Test
    fun `GIVEN a key being changed WHEN pressing the other key of the shortcut THEN ends the edit unchanged`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                key = "space",
            )

            // When
            pressKey("k")

            // Then
            assertNothingChanged()
        }

    @Test
    fun `GIVEN a key being changed WHEN pressing one without a name THEN refuses it as unsupported`() = runTest {
        // Given
        prepareScenario()
        clickKey(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "f",
        )

        // When
        pressKey(null)

        // Then
        assertRefused(
            refusal = EpisodePlayerShortcutRefusal.Unsupported,
            reason = "unsupported",
        )
    }

    @Test
    fun `GIVEN a key being changed WHEN pressing a reserved key THEN refuses it as reserved`() = runTest {
        // Given
        prepareScenario()
        clickKey(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "f",
        )

        // When
        pressKey("3")

        // Then
        assertRefused(
            refusal = EpisodePlayerShortcutRefusal.Reserved("3"),
            reason = "reserved",
        )
    }

    @Test
    fun `GIVEN a player without its own volume WHEN pressing Shift and Up THEN refuses it as reserved`() = runTest {
        // Given
        prepareScenario(hasOwnVolume = false)
        clickKey(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "f",
        )

        // When
        pressKey("shift+up")

        // Then
        assertRefused(
            refusal = EpisodePlayerShortcutRefusal.Reserved("shift+up"),
            reason = "reserved",
        )
    }

    @Test
    fun `GIVEN a key being changed WHEN pressing one of another shortcut THEN refuses it naming that shortcut`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )

            // When
            pressKey("m")

            // Then
            assertRefused(
                refusal = EpisodePlayerShortcutRefusal.Conflict(
                    key = "m",
                    shortcut = EpisodePlayerShortcut.MUTE,
                ),
                reason = "conflict",
            )
        }

    @Test
    fun `GIVEN a player without its own volume WHEN pressing M THEN saves it`() = runTest {
        // Given
        prepareScenario(hasOwnVolume = false)
        clickKey(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "f",
        )

        // When
        pressKey("m")

        // Then
        assertEquals(mapOf("full_screen" to listOf("m")), savedKeys.value)
    }

    @Test
    fun `GIVEN a saved name this version does not know WHEN pressing its key THEN gives it to the shortcut`() =
        runTest {
            // Given
            prepareScenario(saved = mapOf("picture_in_picture" to listOf("x")))
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )

            // When
            pressKey("x")

            // Then
            assertEquals(listOf("x"), keysOf(EpisodePlayerShortcut.FULL_SCREEN))
            assertNull(editor.edit.value)
        }

    @Test
    fun `GIVEN three keys refused WHEN pressing a free one THEN tracks each refusal once and saves the free one`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            pressKey("m")
            pressKey("?")
            pressKey(null)

            // When
            pressKey("x")

            // Then
            assertEquals(
                listOf(
                    refused("conflict"),
                    refused("reserved"),
                    refused("unsupported"),
                    changed(
                        shortcut = "full_screen",
                        isReplacement = false,
                    ),
                ),
                trackedEvents,
            )
            assertEquals(mapOf("full_screen" to listOf("x")), savedKeys.value)
            assertNull(editor.edit.value)
        }

    @Test
    fun `GIVEN a conflict WHEN replacing THEN takes the key from the other shortcut and saves only the change`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            pressKey("k")
            trackedEvents.clear()

            // When
            editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnReplaceClick)

            // Then
            assertEquals(mapOf("full_screen" to listOf("k")), savedKeys.value)
            assertEquals(listOf("space"), keysOf(EpisodePlayerShortcut.PLAY_PAUSE))
            assertNull(editor.edit.value)
            assertEquals(
                listOf(
                    changed(
                        shortcut = "full_screen",
                        isReplacement = true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a conflict with a shortcut of one key WHEN replacing THEN the other stays in the list without keys`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            pressKey("t")

            // When
            editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnReplaceClick)

            // Then
            assertEquals(emptyList(), keysOf(EpisodePlayerShortcut.THEATER_MODE))
        }

    @Test
    fun `GIVEN no edit WHEN replacing THEN changes nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnReplaceClick)

        // Then
        assertNothingChanged()
    }

    @Test
    fun `GIVEN a reserved key pressed after a conflict WHEN replacing THEN keeps the refusal and changes nothing`() =
        runTest {
            // Given
            prepareScenario()
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            pressKey("k")
            pressKey("3")
            trackedEvents.clear()

            // When
            editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnReplaceClick)

            // Then
            assertEquals(
                edit(
                    shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                    key = "f",
                    refusal = EpisodePlayerShortcutRefusal.Reserved("3"),
                ),
                editor.edit.value,
            )
            assertTrue(savedWrites.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a conflict WHEN cancelling THEN ends the edit with the keys as they were`() = runTest {
        // Given
        prepareScenario()
        clickKey(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "f",
        )
        pressKey("k")
        trackedEvents.clear()

        // When
        editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnCancelClick)

        // Then
        assertNothingChanged()
    }

    @Test
    fun `GIVEN a default key taken WHEN filling the empty slot THEN adds the key to the one left`() = runTest {
        // Given
        prepareScenario(saved = mapOf("full_screen" to listOf("k")))
        clickKey(
            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
            key = null,
        )

        // When
        pressKey("x")

        // Then
        assertEquals(listOf("space", "x"), keysOf(EpisodePlayerShortcut.PLAY_PAUSE))
        assertNull(editor.edit.value)
    }

    @Test
    fun `GIVEN a shortcut that took a default key WHEN it goes back to its own THEN the key returns by itself`() =
        runTest {
            // Given
            prepareScenario(saved = mapOf("full_screen" to listOf("k")))
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "k",
            )

            // When
            pressKey("f")

            // Then
            assertEquals(emptyMap(), savedKeys.value)
            assertEquals(listOf("space", "k"), keysOf(EpisodePlayerShortcut.PLAY_PAUSE))
        }

    @Test
    fun `GIVEN changed keys and an edit WHEN restoring the defaults THEN ends the edit and forgets every change`() =
        runTest {
            // Given
            prepareScenario(
                saved = mapOf(
                    "full_screen" to listOf("k"),
                    "subtitles" to listOf("s"),
                ),
            )
            clickKey(
                shortcut = EpisodePlayerShortcut.MUTE,
                key = "m",
            )

            // When
            editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnRestoreDefaultsClick)

            // Then
            assertEquals(emptyMap(), savedKeys.value)
            assertNull(editor.edit.value)
        }

    @Test
    fun `GIVEN a pressed key still being checked WHEN cancelling THEN the edit does not come back`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario(isReadHanging = true)
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            backgroundScope.launch { pressKey("k") }

            // When
            editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnCancelClick)
            readGate.complete(Unit)

            // Then
            assertNull(editor.edit.value)
        }

    @Test
    fun `GIVEN a pressed key still being checked WHEN pressing another THEN the shortcut gets one key`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            prepareScenario(isReadHanging = true)
            clickKey(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
            )
            backgroundScope.launch { pressKey("x") }

            // When
            backgroundScope.launch { pressKey("y") }
            readGate.complete(Unit)

            // Then
            assertEquals(1, keysOf(EpisodePlayerShortcut.FULL_SCREEN).size)
        }

    private suspend fun clickKey(
        shortcut: EpisodePlayerShortcut,
        key: String?,
    ) {
        editor.onEvent(
            EpisodePlayerShortcutEditUiEvent.OnKeyClick(
                shortcut = shortcut,
                key = key,
            ),
        )
    }

    private suspend fun pressKey(key: String?) {
        editor.onEvent(EpisodePlayerShortcutEditUiEvent.OnNewKeyPress(key))
    }

    private suspend fun keysOf(shortcut: EpisodePlayerShortcut): List<String> = editor
        .observeShortcuts()
        .first()
        .first { model: EpisodePlayerShortcutUiModel -> model.shortcut == shortcut }
        .keys

    private fun edit(
        shortcut: EpisodePlayerShortcut,
        key: String?,
        refusal: EpisodePlayerShortcutRefusal? = null,
    ): EpisodePlayerShortcutEditUiModel = EpisodePlayerShortcutEditUiModel(
        shortcut = shortcut,
        key = key,
        refusal = refusal,
    )

    private fun refused(reason: String): Pair<String, Map<String, Any>> = "episode_player_shortcut_refused" to mapOf(
        "shortcut" to "full_screen",
        "reason" to reason,
    )

    private fun changed(
        shortcut: String,
        isReplacement: Boolean,
    ): Pair<String, Map<String, Any>> = "episode_player_shortcut_changed" to mapOf(
        "shortcut" to shortcut,
        "is_replacement" to isReplacement,
    )

    private fun assertRefused(
        refusal: EpisodePlayerShortcutRefusal,
        reason: String,
    ) {
        assertEquals(
            edit(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                key = "f",
                refusal = refusal,
            ),
            editor.edit.value,
        )
        assertEquals(listOf(refused(reason)), trackedEvents)
        assertTrue(savedWrites.isEmpty())
    }

    private fun assertNothingChanged() {
        assertNull(editor.edit.value)
        assertTrue(savedWrites.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun prepareScenario(
        saved: Map<String, List<String>> = emptyMap(),
        hasOwnVolume: Boolean = true,
        isReadHanging: Boolean = false,
    ) {
        savedKeys = MutableStateFlow(saved)
        savedWrites = mutableListOf()
        trackedEvents = mutableListOf()
        readGate = CompletableDeferred()
        if (!isReadHanging) readGate.complete(Unit)
        editor = EpisodePlayerShortcutEditor(
            observeEpisodeShortcutKeys = { savedKeys.onStart { readGate.await() } },
            setEpisodeShortcutKeys = { keys ->
                savedWrites += keys
                savedKeys.value = keys
            },
            keysResolver = EpisodePlayerShortcutKeysResolver(hasOwnVolume),
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }
}
