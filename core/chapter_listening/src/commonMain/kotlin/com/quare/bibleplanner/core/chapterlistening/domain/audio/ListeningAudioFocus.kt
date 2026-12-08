package com.quare.bibleplanner.core.chapterlistening.domain.audio

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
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

    // Why: a command or an interruption for an owner not listening yet is dropped, not replayed once it starts.
    private val commandFlows = ListeningAudioOwner.entries.associateWith {
        MutableSharedFlow<ListeningRemoteCommand>(
            extraBufferCapacity = BUFFER_CAPACITY,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    }
    private val interruptionFlows = ListeningAudioOwner.entries.associateWith {
        MutableSharedFlow<AudioInterruptionModel>(
            extraBufferCapacity = BUFFER_CAPACITY,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    }
    private val eventChannels = ListeningAudioOwner.entries.associateWith {
        Channel<ChapterAudioPlayerEvent>(Channel.UNLIMITED)
    }
    private val playOwners = mutableMapOf<Int, RoutedPlaybackId>()
    private val lastNowPlaying = mutableMapOf<ListeningAudioOwner, NowPlayingModel>()
    private var globalPlaybackId = 0
    private var unclaimedPublisher: ListeningAudioOwner? = null
    private var replacedOwner: ListeningAudioOwner? = null
    private val players = ListeningAudioOwner.entries.associateWith { owner ->
        OwnedChapterAudioPlayer(
            owner = owner,
            focus = this,
        )
    }
    private val sessions = ListeningAudioOwner.entries.associateWith { owner ->
        OwnedListeningMediaSession(
            owner = owner,
            focus = this,
        )
    }

    init {
        scope.launch {
            mediaSession.commands.collect { command ->
                findRecipients().forEach { commandFlows.getValue(it).tryEmit(command) }
            }
        }
        scope.launch {
            mediaSession.interruptions.collect { interruption ->
                findRecipients().forEach { recipient -> interruptionFlows.getValue(recipient).tryEmit(interruption) }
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

    // Why: one view per owner, since each owner's events and commands reach a single collector.
    fun playerFor(owner: ListeningAudioOwner): ChapterAudioPlayer = players.getValue(owner)

    fun sessionFor(owner: ListeningAudioOwner): ListeningMediaSession = sessions.getValue(owner)

    fun claim(owner: ListeningAudioOwner) {
        val previous = ownerState.value
        if (previous == owner) return
        unclaimedPublisher = null
        if (previous != null) {
            // Why: the replaced owner pauses while it still owns the player, but its paused Now Playing isn't shown.
            replacedOwner = previous
            clients[previous]?.onReplaced()
            replacedOwner = null
        }
        ownerState.value = owner
        lastNowPlaying[owner]?.let(mediaSession::update)
    }

    fun isOwner(owner: ListeningAudioOwner): Boolean = ownerState.value == owner

    /*
     * Why: before anyone activates the session (a chapter still loading its first segment), its Now Playing still
     * shows and keeps the device awake, as it did before the session was shared.
     */
    private fun isOwnerOrUnclaimed(owner: ListeningAudioOwner): Boolean = if (ownerState.value == null) {
        unclaimedPublisher == null || unclaimedPublisher == owner
    } else {
        ownerState.value == owner && replacedOwner != owner
    }

    val isSupported: Boolean get() = audioPlayer.isSupported

    val supportsStreaming: Boolean get() = audioPlayer.supportsStreaming

    fun readPosition(owner: ListeningAudioOwner): Duration = if (isOwner(owner)) audioPlayer.position else Duration.ZERO

    fun observePlayerEvents(owner: ListeningAudioOwner): Flow<ChapterAudioPlayerEvent> =
        eventChannels.getValue(owner).receiveAsFlow()

    fun observeCommands(owner: ListeningAudioOwner): Flow<ListeningRemoteCommand> = commandFlows.getValue(owner)

    fun observeInterruptions(owner: ListeningAudioOwner): Flow<AudioInterruptionModel> =
        interruptionFlows.getValue(owner)

    fun play(
        owner: ListeningAudioOwner,
        source: ListeningAudioSource,
        position: Duration,
        speed: Float,
        playbackId: Int,
    ) {
        if (!isOwner(owner)) return
        val id = ++globalPlaybackId
        // Why: only an owner's latest play can still report; its older ones are already ignored by that owner.
        playOwners.entries.removeAll { (_, routed) -> routed.owner == owner }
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

    // Why: a session the system refuses (during a call) leaves the other owner as it was, interrupted or playing.
    fun requestActivation(owner: ListeningAudioOwner): Boolean {
        val isActivated = mediaSession.requestActivation()
        if (isActivated) claim(owner)
        return isActivated
    }

    fun update(
        owner: ListeningAudioOwner,
        nowPlaying: NowPlayingModel,
    ) {
        lastNowPlaying[owner] = nowPlaying
        if (!isOwnerOrUnclaimed(owner)) return
        // Why: while nobody owns the session, the first owner to show something keeps it until someone claims it.
        if (ownerState.value == null) unclaimedPublisher = owner
        mediaSession.update(nowPlaying)
    }

    fun deactivate(owner: ListeningAudioOwner) {
        lastNowPlaying.remove(owner)
        if (!isOwnerOrUnclaimed(owner)) return
        mediaSession.deactivate()
        ownerState.value = null
        unclaimedPublisher = null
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

    private companion object {
        const val BUFFER_CAPACITY = 16
    }
}
