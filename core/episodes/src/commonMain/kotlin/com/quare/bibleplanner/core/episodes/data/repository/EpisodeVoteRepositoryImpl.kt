package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeVoteRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeVoteMapper
import com.quare.bibleplanner.core.episodes.data.model.EpisodePendingVoteModel
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/*
 * Why: a vote is written straight to the server, not through the offline-first sync (the Room database has no room
 * for one more table), so this keeps what the server holds and the votes tapped since, which show at once; a tap the
 * server refuses stops showing, and the server's vote shows again.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeVoteRepositoryImpl(
    private val remoteDataSource: EpisodeVoteRemoteDataSource,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val voteMapper: EpisodeVoteMapper,
) : EpisodeVoteRepository {
    // Why: a key with a null value is known to have no vote on the server; a missing key wasn't fetched yet.
    private val savedVotes = MutableStateFlow<Map<EpisodeVoteKeyModel, EpisodeVoteModel?>>(emptyMap())

    // Why: the last tap of each key the server hasn't answered yet, which shows over the saved vote.
    private val pendingVotes = MutableStateFlow<Map<EpisodeVoteKeyModel, EpisodePendingVoteModel>>(emptyMap())
    private val fetchingKeys = MutableStateFlow<Set<EpisodeVoteKeyModel>>(emptySet())
    private val lastTapId = MutableStateFlow(0L)

    // Why: two quick taps reach the server in the order they were made, so the last one is what stays.
    private val writeMutex = Mutex()

    override fun observeVote(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?> = observeAuthenticatedUserId()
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
        val result = writeMutex.withLock {
            suspendRunCatching {
                write(
                    key = key,
                    vote = vote,
                    language = language,
                )
            }.onSuccess { savedVotes.update { latest -> latest + (key to vote) } }
        }
        // Why: a later tap still waiting for the server keeps showing; only this tap's own vote stops.
        pendingVotes.update { latest -> if (latest[key]?.tapId == tapId) latest - key else latest }
        result.getOrThrow()
    }

    // Why: what is known shows at once (nothing yet for an account just signed in) while the server is asked.
    private fun observeKey(key: EpisodeVoteKeyModel): Flow<EpisodeVoteModel?> = channelFlow {
        launch { fetchIfMissing(key) }
        combine(
            savedVotes,
            pendingVotes,
        ) { saved, pending ->
            val tapped = pending[key]
            if (tapped == null) saved[key] else tapped.vote
        }.collect(::send)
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

    // Why: a vote the server saved while this fetch ran is newer than the fetch's answer, so the answer is dropped.
    private suspend fun fetchIfMissing(key: EpisodeVoteKeyModel) {
        if (key in savedVotes.value) return
        val isAlreadyFetching = key in fetchingKeys.getAndUpdate { keys -> keys + key }
        if (isAlreadyFetching) return
        suspendRunCatching { remoteDataSource.fetchVoteOrNull(key) }.onSuccess { dto ->
            val vote = dto?.vote?.let(voteMapper::fromValueOrNull)
            savedVotes.update { latest -> if (key in latest) latest else latest + (key to vote) }
        }
        fetchingKeys.update { keys -> keys - key }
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
