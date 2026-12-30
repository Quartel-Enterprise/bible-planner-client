package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeVoteRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.datasource.KeptEpisodeVoteStore
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeVoteMapper
import com.quare.bibleplanner.core.episodes.data.model.EpisodePendingVoteModel
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel
import com.quare.bibleplanner.core.episodes.data.model.KeptEpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/*
 * Why: a vote is written straight to the server, not through the offline-first sync (when it was written, the Room
 * database had no room for one more table, which the Room module's room.validationSplitSize has lifted since), so this
 * keeps what the server holds and the votes tapped since, which show at once; a tap the server refuses stops showing,
 * and the server's vote shows again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeVoteRepositoryImpl(
    private val remoteDataSource: EpisodeVoteRemoteDataSource,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val voteMapper: EpisodeVoteMapper,
    private val applicationScope: ApplicationScope,
    private val isSignedOut: IsSignedOut,
    private val keptVoteStore: KeptEpisodeVoteStore,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : EpisodeVoteRepository {
    // Why: a vote kept for sign-in is saved only by a sign-in soon after the tap, not by one much later.
    private val signInWindow: Duration = 10.minutes

    // Why: a key with a null value is known to have no vote on the server; a missing key wasn't fetched yet.
    private val savedVotes = MutableStateFlow<Map<EpisodeVoteKeyModel, EpisodeVoteModel?>>(emptyMap())

    // Why: the last tap of each key the server hasn't answered yet, which shows over the saved vote.
    private val pendingVotes = MutableStateFlow<Map<EpisodeVoteKeyModel, EpisodePendingVoteModel>>(emptyMap())
    private val fetchingKeys = MutableStateFlow<Set<EpisodeVoteKeyModel>>(emptySet())

    // Why: how many saves of each key the server accepted, so a fetch that a save overtook drops its older answer.
    private val savedWriteCounts = MutableStateFlow<Map<EpisodeVoteKeyModel, Int>>(emptyMap())
    private val lastTapId = MutableStateFlow(0L)

    // Why: two quick taps reach the server in the order they were made, so the last one is what stays.
    private val writeMutex = Mutex()

    // Why: a save the server accepted can't land between a fetch's check of the counts and its update, and be lost.
    private val stateMutex = Mutex()

    override fun observeVote(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?> = observeVoteOwner()
        .distinctUntilChanged()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                observeKey(
                    createKey(
                        userId = userId,
                        bookId = bookId,
                        episode = episode,
                    ),
                )
            }
        }.distinctUntilChanged()

    // Why: a session whose refresh failed is still the person's, so their votes stay on screen while it heals.
    private fun observeVoteOwner(): Flow<String?> = flow {
        var owner: String? = null
        observeAuthenticatedUserId().collect { userId ->
            owner = userId ?: owner.takeUnless { isSignedOut() }
            emit(owner)
        }
    }

    override suspend fun setVote(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        val userId = checkNotNull(getAuthenticatedUserId()) { "A vote needs an account" }
        val key = createKey(
            userId = userId,
            bookId = bookId,
            episode = episode,
        )
        val tapId = lastTapId.updateAndGet { id -> id + 1 }
        pendingVotes.update { latest ->
            latest + (
                key to EpisodePendingVoteModel(
                    vote = vote,
                    tapId = tapId,
                )
            )
        }
        // Why: the save outlives the screen that asked for it, so a page closed mid-save still settles the vote.
        applicationScope
            .async {
                try {
                    writeMutex.withLock {
                        suspendRunCatching {
                            write(
                                key = key,
                                vote = vote,
                                language = language,
                            )
                        }.onSuccess {
                            stateMutex.withLock {
                                savedVotes.update { latest -> latest + (key to vote) }
                                savedWriteCounts.update { counts -> counts + (key to (counts[key] ?: 0) + 1) }
                            }
                        }
                    }
                } finally {
                    // Why: a later tap still waiting for the server keeps showing; only this tap's own vote stops.
                    pendingVotes.update { latest -> if (latest[key]?.tapId == tapId) latest - key else latest }
                }
            }.await()
            .getOrThrow()
    }

    override suspend fun keepVoteForSignIn(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        keptVoteStore.keep(
            KeptEpisodeVoteModel(
                book = bookSlugMapper.toSlug(bookId),
                episode = episode,
                vote = vote?.let(voteMapper::toValue),
                languageTag = languageMapper.toTag(language),
                tappedAtMillis = currentTimestampProvider.getCurrentTimestamp(),
            ),
        )
    }

    override suspend fun applyVoteKeptForSignIn() {
        val kept = keptVoteStore.takeOrNull() ?: return
        val age = (currentTimestampProvider.getCurrentTimestamp() - kept.tappedAtMillis).milliseconds
        if (age > signInWindow) return
        setVote(
            bookId = bookSlugMapper.fromSlug(kept.book) ?: return,
            episode = kept.episode,
            vote = kept.vote?.let { value -> voteMapper.fromValueOrNull(value) ?: return },
            language = languageMapper.fromTag(kept.languageTag) ?: return,
        )
    }

    // Why: what is known shows at once (nothing yet for an account just signed in) while the server is asked.
    private fun observeKey(key: EpisodeVoteKeyModel): Flow<EpisodeVoteModel?> = combine(
        savedVotes,
        pendingVotes,
    ) { saved, pending ->
        val tapped = pending[key]
        if (tapped == null) saved[key] else tapped.vote
    }.onStart {
        // Why: the fetch belongs to no one screen, so a screen closed mid-fetch leaves the answer to the others.
        applicationScope.launch { fetch(key) }
    }

    private suspend fun write(
        key: EpisodeVoteKeyModel,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        if (vote == null) {
            remoteDataSource.delete(key)
        } else {
            remoteDataSource.upsert(
                EpisodeVoteDto(
                    userId = key.userId,
                    book = key.book,
                    episode = key.episode,
                    vote = voteMapper.toValue(vote),
                    language = languageMapper.toTag(language),
                ),
            )
        }
    }

    /*
     * Why: each new look asks the server again, so a vote changed on another device shows; a save the server accepted
     * while the fetch ran is newer than the fetch's answer, which is then dropped.
     */
    private suspend fun fetch(key: EpisodeVoteKeyModel) {
        val isAlreadyFetching = key in fetchingKeys.getAndUpdate { keys -> keys + key }
        if (isAlreadyFetching) return
        try {
            val writeCountBefore = savedWriteCounts.value[key]
            suspendRunCatching { remoteDataSource.fetchVoteOrNull(key) }.onSuccess { dto ->
                stateMutex.withLock {
                    if (savedWriteCounts.value[key] == writeCountBefore) {
                        savedVotes.update { latest -> latest + (key to dto?.vote?.let(voteMapper::fromValueOrNull)) }
                    }
                }
            }
        } finally {
            fetchingKeys.update { keys -> keys - key }
        }
    }

    private fun createKey(
        userId: String,
        bookId: BookId,
        episode: Int,
    ): EpisodeVoteKeyModel = EpisodeVoteKeyModel(
        userId = userId,
        book = bookSlugMapper.toSlug(bookId),
        episode = episode,
    )
}
