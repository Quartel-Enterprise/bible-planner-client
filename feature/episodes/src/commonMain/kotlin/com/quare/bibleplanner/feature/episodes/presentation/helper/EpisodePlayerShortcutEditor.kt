package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeShortcutKeys
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeShortcutKeys
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutRefusal
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Why: the player's keys, kept on the device, and the one the person is changing in their list.
internal class EpisodePlayerShortcutEditor(
    private val observeEpisodeShortcutKeys: ObserveEpisodeShortcutKeys,
    private val setEpisodeShortcutKeys: SetEpisodeShortcutKeys,
    private val keysResolver: EpisodePlayerShortcutKeysResolver,
    private val trackEvent: TrackEvent,
) {
    val edit: StateFlow<EpisodePlayerShortcutEditUiModel?>
        field = MutableStateFlow<EpisodePlayerShortcutEditUiModel?>(null)

    // Why: a change reads the saved keys and writes them back, so two in a row mustn't interleave and lose the first.
    private val writeMutex = Mutex()

    fun observeShortcuts(): Flow<List<EpisodePlayerShortcutUiModel>> =
        observeEpisodeShortcutKeys().map(keysResolver::resolve)

    fun close() {
        edit.value = null
    }

    suspend fun onEvent(event: EpisodePlayerShortcutEditUiEvent) {
        when (event) {
            is EpisodePlayerShortcutEditUiEvent.OnKeyClick -> open(event)

            is EpisodePlayerShortcutEditUiEvent.OnNewKeyPress -> onNewKeyPress(event.key)

            EpisodePlayerShortcutEditUiEvent.OnReplaceClick -> replace()

            EpisodePlayerShortcutEditUiEvent.OnCancelClick -> close()

            EpisodePlayerShortcutEditUiEvent.OnRestoreDefaultsClick -> {
                close()
                writeMutex.withLock { setEpisodeShortcutKeys(emptyMap()) }
            }
        }
    }

    private fun open(event: EpisodePlayerShortcutEditUiEvent.OnKeyClick) {
        if (!event.shortcut.isEditable) return
        edit.value = EpisodePlayerShortcutEditUiModel(
            shortcut = event.shortcut,
            key = event.key,
            refusal = null,
        )
    }

    private suspend fun onNewKeyPress(key: String?) {
        val current = edit.value ?: return
        val owner = key?.let { pressed ->
            observeShortcuts().first().find { model -> pressed in model.keys }?.shortcut
        }
        // Why: the change ended while the saved keys were read, cancelled or by a key pressed just before this one.
        if (edit.value != current) return
        when {
            key == null -> refuse(
                current = current,
                refusal = EpisodePlayerShortcutRefusal.Unsupported,
                reason = REASON_UNSUPPORTED,
            )

            keysResolver.isReserved(key) -> refuse(
                current = current,
                refusal = EpisodePlayerShortcutRefusal.Reserved(key),
                reason = REASON_RESERVED,
            )

            owner == null -> save(
                current = current,
                key = key,
                isReplacement = false,
            )

            // Why: the shortcut's own key again, this one or its other one, so there is nothing to change.
            owner == current.shortcut -> close()

            else -> refuse(
                current = current,
                refusal = EpisodePlayerShortcutRefusal.Conflict(
                    key = key,
                    shortcut = owner,
                ),
                reason = REASON_CONFLICT,
            )
        }
    }

    private fun refuse(
        current: EpisodePlayerShortcutEditUiModel,
        refusal: EpisodePlayerShortcutRefusal,
        reason: String,
    ) {
        edit.value = current.copy(refusal = refusal)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_REFUSED,
            params = mapOf(
                AnalyticsParams.SHORTCUT to current.shortcut.key,
                AnalyticsParams.REASON to reason,
            ),
        )
    }

    private suspend fun replace() {
        val current = edit.value ?: return
        val conflict = current.refusal as? EpisodePlayerShortcutRefusal.Conflict ?: return
        save(
            current = current,
            key = conflict.key,
            isReplacement = true,
        )
    }

    private suspend fun save(
        current: EpisodePlayerShortcutEditUiModel,
        key: String,
        isReplacement: Boolean,
    ) {
        close()
        writeMutex.withLock {
            setEpisodeShortcutKeys(
                keysResolver.createChange(
                    changedKeys = observeEpisodeShortcutKeys().first(),
                    shortcut = current.shortcut,
                    previousKey = current.key,
                    newKey = key,
                ),
            )
        }
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_CHANGED,
            params = mapOf(
                AnalyticsParams.SHORTCUT to current.shortcut.key,
                AnalyticsParams.IS_REPLACEMENT to isReplacement,
            ),
        )
    }

    private companion object {
        const val REASON_UNSUPPORTED = "unsupported"
        const val REASON_RESERVED = "reserved"
        const val REASON_CONFLICT = "conflict"
    }
}
