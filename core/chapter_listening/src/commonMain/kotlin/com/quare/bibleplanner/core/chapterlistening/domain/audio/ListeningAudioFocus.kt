package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration

/*
 * Why: the platform player and media session each deliver their commands and events once, and either owner could
 * otherwise pause, release or retitle what the other is playing. This hands each owner a view of them that only
 * reaches the real ones while it owns the focus, and routes what they report to the owner it belongs to.
 */
internal class ListeningAudioFocus(
    private val audioPlayer: ChapterAudioPlayer,
    private val mediaSession: ListeningMediaSession,
    scope: CoroutineScope,
) {
    private val ownerState = MutableStateFlow<ListeningAudioOwner?>(null)
    val owner: StateFlow<ListeningAudioOwner?> = ownerState.asStateFlow()

    private val clients = mutableMapOf<ListeningAudioOwner, ListeningAudioClient>()
    private val commandChannels = ListeningAudioOwner.entries.associateWith {
        Channel<ListeningRemoteCommand>(Channel.UNLIMITED)
    }
    private val interruptionChannels = ListeningAudioOwner.entries.associateWith {
        Channel<AudioInterruptionModel>(Channel.UNLIMITED)
    }
    private val eventChannels = ListeningAudioOwner.entries.associateWith {
        Channel<ChapterAudioPlayerEvent>(Channel.UNLIMITED)
    }
    private val playOwners = mutableMapOf<Int, RoutedPlaybackId>()
    private val lastNowPlaying = mutableMapOf<ListeningAudioOwner, NowPlayingModel>()
    private var globalPlaybackId = 0

    init {
        scope.launch {
            mediaSession.commands.collect { command ->
                findRecipients().forEach { commandChannels.getValue(it).trySend(command) }
            }
        }
        scope.launch {
            mediaSession.interruptions.collect { interruption ->
                findRecipients().forEach { recipient -> interruptionChannels.getValue(recipient).trySend(interruption) }
            }
        }
        scope.launch {
            audioPlayer.events.collect { event ->
                playOwners[event.playbackId]?.let { routed ->
                    eventChannels.getValue(routed.owner).trySend(event.withPlaybackId(routed.localId))
                }
            }
        }
    }

    fun register(
        owner: ListeningAudioOwner,
        client: ListeningAudioClient,
    ) {
        clients[owner] = client
    }

    fun playerFor(owner: ListeningAudioOwner): ChapterAudioPlayer = OwnedChapterAudioPlayer(
        owner = owner,
        focus = this,
    )

    fun sessionFor(owner: ListeningAudioOwner): ListeningMediaSession = OwnedListeningMediaSession(
        owner = owner,
        focus = this,
    )

    fun claim(owner: ListeningAudioOwner) {
        val previous = ownerState.value
        if (previous == owner) return
        if (previous != null) clients[previous]?.onReplaced()
        ownerState.value = owner
        lastNowPlaying[owner]?.let(mediaSession::update)
    }

    fun isOwner(owner: ListeningAudioOwner): Boolean = ownerState.value == owner

    val isSupported: Boolean get() = audioPlayer.isSupported

    val supportsStreaming: Boolean get() = audioPlayer.supportsStreaming

    fun readPosition(owner: ListeningAudioOwner): Duration = if (isOwner(owner)) audioPlayer.position else Duration.ZERO

    fun observePlayerEvents(owner: ListeningAudioOwner): Flow<ChapterAudioPlayerEvent> =
        eventChannels.getValue(owner).receiveAsFlow()

    fun observeCommands(owner: ListeningAudioOwner): Flow<ListeningRemoteCommand> =
        commandChannels.getValue(owner).receiveAsFlow()

    fun observeInterruptions(owner: ListeningAudioOwner): Flow<AudioInterruptionModel> =
        interruptionChannels.getValue(owner).receiveAsFlow()

    fun play(
        owner: ListeningAudioOwner,
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    ) {
        if (!isOwner(owner)) return
        val id = ++globalPlaybackId
        playOwners[id] = RoutedPlaybackId(
            owner = owner,
            localId = playbackId,
        )
        audioPlayer.play(
            source = source,
            position = position,
            speed = speed,
            playbackId = id,
        )
    }

    fun runIfOwner(
        owner: ListeningAudioOwner,
        action: ChapterAudioPlayer.() -> Unit,
    ) {
        if (isOwner(owner)) audioPlayer.action()
    }

    fun requestActivation(owner: ListeningAudioOwner): Boolean {
        claim(owner)
        return mediaSession.requestActivation()
    }

    fun update(
        owner: ListeningAudioOwner,
        nowPlaying: NowPlayingModel,
    ) {
        lastNowPlaying[owner] = nowPlaying
        if (isOwner(owner)) mediaSession.update(nowPlaying)
    }

    fun deactivate(owner: ListeningAudioOwner) {
        lastNowPlaying.remove(owner)
        if (!isOwner(owner)) return
        mediaSession.deactivate()
        ownerState.value = null
    }

    /*
     * Why: with no owner yet (a chapter still loading before it activates the session), a call or a lock-screen
     * command still reaches everyone, as it did before there were two; one with nothing playing ignores it.
     */
    private fun findRecipients(): Collection<ListeningAudioOwner> = ownerState.value?.let(::listOf)
        ?: ListeningAudioOwner.entries

    private fun ChapterAudioPlayerEvent.withPlaybackId(localId: Int): ChapterAudioPlayerEvent = when (this) {
        is ChapterAudioPlayerEvent.Ended -> copy(playbackId = localId)
        is ChapterAudioPlayerEvent.Failed -> copy(playbackId = localId)
    }
}
