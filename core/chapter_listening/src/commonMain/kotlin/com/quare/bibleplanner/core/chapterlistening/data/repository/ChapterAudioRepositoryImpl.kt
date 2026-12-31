package com.quare.bibleplanner.core.chapterlistening.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioCacheDataSource
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioRemoteDataSource
import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ChapterAudioResponseDto
import com.quare.bibleplanner.core.chapterlistening.data.exception.ChapterAudioDownloadException
import com.quare.bibleplanner.core.chapterlistening.data.exception.isUnauthorized
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ChapterAudioMapper
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioFailureModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioResultModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterAudioRepository
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.supabase.readBodyField
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.Url
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ChapterAudioRepositoryImpl(
    private val remoteDataSource: ChapterAudioRemoteDataSource,
    private val cacheDataSource: ChapterAudioCacheDataSource,
    private val bookIdWireNameMapper: BookIdWireNameMapper,
    private val chapterAudioMapper: ChapterAudioMapper,
    private val unlockRepository: ChapterListeningUnlockRepository,
    private val dateProvider: ListeningDateProvider,
    private val json: Json,
) : ChapterAudioRepository {
    private val accountAnswerTimeout: Duration = 5.seconds
    private val stateMutex = Mutex()

    // Why: playing a chapter while it is being prefetched waits for that download, but never for another chapter's.
    private val downloadLocks = mutableMapOf<String, ChapterLock>()

    // Why: a cached chapter is checked against the server once per launch, so a corrected revision replaces it.
    private val checkedChapterKeys = mutableSetOf<String>()
    private val checkingChapterKeys = mutableSetOf<String>()

    override suspend fun loadChapterAudio(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
        isForPlayback: Boolean,
    ): ChapterAudioResultModel {
        val unlock = findUnlock(chapter)
        return try {
            loadUnlockedChapterAudio(
                bibleVersionId = bibleVersionId,
                chapter = chapter,
                isForPlayback = isForPlayback,
                unlock = unlock,
            ).also { result ->
                val isPlayable = isForPlayback && result is ChapterAudioResultModel.Ready
                if (isPlayable && unlock?.isKnownByAccount != true) markUnlockPlayed(chapter)
            }
        } catch (cancellation: CancellationException) {
            // Why: whoever stops while the audio is still being prepared heard nothing.
            if (isForPlayback) withContext(NonCancellable) { giveBackFreeUnlock(chapter) }
            throw cancellation
        }
    }

    override suspend fun refresh(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
    ) {
        val chapterKey = toChapterKey(
            toRequest(
                bibleVersionId = bibleVersionId,
                chapter = chapter,
                unlockSource = null,
            ),
        )
        val shouldCheck = stateMutex.withLock {
            chapterKey !in checkedChapterKeys && checkingChapterKeys.add(chapterKey)
        }
        if (!shouldCheck) return
        // Why: a check that failed or was cancelled (offline, the chapter changed) is tried again the next time.
        try {
            suspendRunCatching {
                // Why: a chapter no longer cached has nothing to replace, so it costs no server call.
                if (cacheDataSource.findFileName(chapterKey) == null) return@suspendRunCatching
                // Why: read only once the check goes ahead, since every chapter left asks for one.
                val unlock = findUnlock(chapter)
                val request = toRequest(
                    bibleVersionId = bibleVersionId,
                    chapter = chapter,
                    unlockSource = unlock?.source,
                )
                val response = remoteDataSource.fetchChapterAudio(request)
                confirmUnlock(unlock)
                withChapterLock(chapterKey) {
                    val cachedFileName = cacheDataSource.findFileName(chapterKey)
                    if (cachedFileName != null && cachedFileName != toFileName(response.audioUrl)) {
                        save(
                            response = response,
                            chapterKey = chapterKey,
                        )
                    }
                }
            }.onSuccess {
                stateMutex.withLock { checkedChapterKeys += chapterKey }
            }.onFailure { throwable ->
                Logger.w(throwable) { "Could not check the cached audio of $chapterKey" }
                if (isLimitReached(throwable)) removeUnlock(chapter)
            }
        } finally {
            withContext(NonCancellable) {
                stateMutex.withLock { checkingChapterKeys -= chapterKey }
            }
        }
    }

    override suspend fun evict(audioPath: String) {
        suspendRunCatching { cacheDataSource.remove(audioPath) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not drop the cached audio $audioPath" } }
    }

    private suspend fun loadUnlockedChapterAudio(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
        isForPlayback: Boolean,
        unlock: ListeningUnlockModel?,
    ): ChapterAudioResultModel {
        /*
         * Why: a chapter played without an unlock here is a Pro user's, or one whose access couldn't be checked. The
         * free unlock costs a Pro user nothing, and it makes the server look again at someone who just subscribed.
         */
        val request = toRequest(
            bibleVersionId = bibleVersionId,
            chapter = chapter,
            unlockSource = unlock?.source ?: ListeningUnlockSource.FREE.takeIf { isForPlayback },
        )
        val chapterKey = toChapterKey(request)
        findCached(chapterKey)?.let { cached ->
            val isRefused = unlock?.isKnownByAccount == false && isRefusedByAccount(
                chapterKey = chapterKey,
                request = request,
                unlock = unlock,
            )
            return if (isRefused) {
                ChapterAudioResultModel.Failed(ChapterAudioFailureModel.LIMIT_REACHED)
            } else {
                ChapterAudioResultModel.Ready(cached)
            }
        }
        // Why: a chapter still being prefetched is awaited, not asked of the server a second time.
        return suspendRunCatching {
            withChapterLock(chapterKey) {
                findCached(chapterKey) ?: download(
                    request = request,
                    chapter = chapter,
                    unlock = unlock,
                    chapterKey = chapterKey,
                )
            }
        }.fold(
            onSuccess = ChapterAudioResultModel::Ready,
            onFailure = { throwable ->
                val failure = toFailure(throwable, chapterKey)
                when {
                    failure == ChapterAudioFailureModel.LIMIT_REACHED -> removeUnlock(chapter)

                    // Why: the chapter waits for the sign-in and plays right after it, which needs it still unlocked.
                    failure == ChapterAudioFailureModel.NOT_SIGNED_IN -> Unit

                    isForPlayback -> giveBackFreeUnlock(chapter)
                }
                ChapterAudioResultModel.Failed(failure)
            },
        )
    }

    private fun toRequest(
        bibleVersionId: String,
        chapter: ChapterLocationModel,
        unlockSource: ListeningUnlockSource?,
    ): ChapterAudioRequestDto = ChapterAudioRequestDto(
        book = bookIdWireNameMapper.map(chapter.bookId),
        chapter = chapter.chapterNumber,
        // Why: a version picked long ago may be stored in lower case, but the server lists them in upper case.
        version = bibleVersionId.uppercase(),
        utcOffsetMinutes = dateProvider.utcOffsetMinutes,
        unlock = unlockSource?.key,
    )

    /*
     * Why: the account learns of every unlock, also one whose audio is already here, or another device could spend the
     * day's chapter again. Offline or too slow, the unlock on this device is enough, and the next play tells it.
     */
    private suspend fun isRefusedByAccount(
        chapterKey: String,
        request: ChapterAudioRequestDto,
        unlock: ListeningUnlockModel,
    ): Boolean {
        val answer = suspendRunCatching {
            withTimeoutOrNull(accountAnswerTimeout) { remoteDataSource.fetchChapterAudio(request) }
        }
        answer.getOrNull()?.let { response ->
            confirmUnlock(unlock)
            markCheckedIfCurrent(
                chapterKey = chapterKey,
                response = response,
            )
        }
        val isRefused = isLimitReached(answer.exceptionOrNull())
        if (isRefused) removeUnlock(unlock.chapter)
        return isRefused
    }

    // Why: this answer spares the refresh its own call. An older file stays unchecked, since replacing it here would delay the play.
    private suspend fun markCheckedIfCurrent(
        chapterKey: String,
        response: ChapterAudioResponseDto,
    ) {
        val cachedFileName = suspendRunCatching { cacheDataSource.findFileName(chapterKey) }.getOrNull()
        if (cachedFileName == toFileName(response.audioUrl)) {
            stateMutex.withLock { checkedChapterKeys += chapterKey }
        }
    }

    // Why: the record of the unlocks only helps the server decide, so one that fails never stops a chapter.
    private suspend fun findUnlock(chapter: ChapterLocationModel): ListeningUnlockModel? =
        suspendRunCatching { unlockRepository.loadTodayUnlocks().find { unlock -> unlock.chapter == chapter } }
            .onFailure { throwable -> Logger.e(throwable) { "Could not read the listening unlock of $chapter" } }
            .getOrNull()

    // Why: a Pro user's chapter has no unlock, and one the account knows needs no write on every download.
    private suspend fun confirmUnlock(unlock: ListeningUnlockModel?) {
        if (unlock == null || unlock.isKnownByAccount) return
        confirmUnlock(unlock.chapter)
    }

    private suspend fun confirmUnlock(chapter: ChapterLocationModel) {
        suspendRunCatching { unlockRepository.confirmUnlock(chapter) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not confirm the listening unlock of $chapter" } }
    }

    private suspend fun removeUnlock(chapter: ChapterLocationModel) {
        suspendRunCatching { unlockRepository.removeUnlock(chapter) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not drop the listening unlock of $chapter" } }
    }

    /*
     * Why: a free listening is only spent by a chapter whose audio came. The server gives its own record back too when
     * it has no audio to answer with.
     */
    private suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel) {
        suspendRunCatching { unlockRepository.giveBackFreeUnlock(chapter) }
            .onFailure { throwable ->
                Logger.e(throwable) { "Could not give the listening unlock of $chapter back" }
            }
    }

    private suspend fun markUnlockPlayed(chapter: ChapterLocationModel) {
        suspendRunCatching { unlockRepository.markUnlockPlayed(chapter) }
            .onFailure { throwable ->
                Logger.e(throwable) { "Could not mark the listening unlock of $chapter as played" }
            }
    }

    private fun toChapterKey(request: ChapterAudioRequestDto): String =
        listOf(request.version, request.book, request.chapter).joinToString(KEY_SEPARATOR)

    // Why: a lock no one holds or waits for is dropped, so listening through whole books doesn't keep one per chapter.
    private suspend fun <T> withChapterLock(
        chapterKey: String,
        block: suspend () -> T,
    ): T {
        val lock = stateMutex.withLock {
            downloadLocks.getOrPut(chapterKey, ::ChapterLock).also { it.holders++ }
        }
        try {
            return lock.mutex.withLock { block() }
        } finally {
            withContext(NonCancellable) {
                stateMutex.withLock {
                    lock.holders--
                    if (lock.holders == 0) downloadLocks -= chapterKey
                }
            }
        }
    }

    // Why: the cache is only a shortcut, so one that can't be read, or holds a broken manifest, means downloading.
    private suspend fun findCached(chapterKey: String): ChapterAudioModel? {
        val cached = suspendRunCatching { cacheDataSource.find(chapterKey) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not read the cached audio of $chapterKey" } }
            .getOrNull() ?: return null
        return suspendRunCatching { chapterAudioMapper.map(cached) }
            .onFailure { throwable ->
                Logger.e(throwable) { "Unreadable cached manifest of $chapterKey" }
                suspendRunCatching { cacheDataSource.remove(cached.audioPath) }
                    .onFailure { removeFailure ->
                        Logger.e(removeFailure) { "Could not drop the audio of $chapterKey" }
                    }
            }.getOrNull()
    }

    private suspend fun download(
        request: ChapterAudioRequestDto,
        chapter: ChapterLocationModel,
        unlock: ListeningUnlockModel?,
        chapterKey: String,
    ): ChapterAudioModel {
        val response = remoteDataSource.fetchChapterAudio(request)
        // Why: a retry finds no unlock, since it was given back, but the request it just made spent it on the account.
        val hasSpentUnlock = request.unlock != null && unlock?.isKnownByAccount != true
        if (hasSpentUnlock) confirmUnlock(chapter)
        stateMutex.withLock { checkedChapterKeys += chapterKey }
        return save(
            response = response,
            chapterKey = chapterKey,
        )
    }

    private suspend fun save(
        response: ChapterAudioResponseDto,
        chapterKey: String,
    ): ChapterAudioModel = coroutineScope {
        /*
         * Why: the manifest downloads alongside the audio, and is parsed as soon as it arrives, so one that
         * can't be read cancels the audio download and is never cached.
         */
        val manifest = async {
            val manifestText = remoteDataSource.downloadText(response.manifestUrl)
            manifestText to chapterAudioMapper.parse(manifestText)
        }
        val cached = cacheDataSource.save(
            chapterKey = chapterKey,
            fileName = toFileName(response.audioUrl),
            readManifest = { manifest.await().first },
            writeAudio = { destination ->
                remoteDataSource.downloadAudio(
                    url = response.audioUrl,
                    destination = destination,
                )
            },
        )
        chapterAudioMapper.map(
            audioPath = cached.audioPath,
            manifest = manifest.await().second,
        )
    }

    // Why: the URL path names the version, cast, text revision and chapter, so a new revision gets a new file.
    private fun toFileName(audioUrl: String): String {
        val path = Url(audioUrl).encodedPath.removePrefix(PATH_SEPARATOR)
        // Why: only the file's own extension goes, never a dot of a directory such as the text revision.
        val name = path.substringAfterLast(PATH_SEPARATOR).substringBeforeLast(EXTENSION_SEPARATOR)
        return (path.substringBeforeLast(PATH_SEPARATOR, missingDelimiterValue = "") + PATH_SEPARATOR + name)
            .removePrefix(PATH_SEPARATOR)
            .replace(PATH_SEPARATOR, FILE_NAME_SEPARATOR)
    }

    private fun toFailure(
        throwable: Throwable,
        chapterKey: String,
    ): ChapterAudioFailureModel {
        val failure = when (throwable) {
            is NotSignedInException -> ChapterAudioFailureModel.NOT_SIGNED_IN

            is RestException -> toFailure(throwable)

            is ChapterAudioDownloadException -> if (throwable.isUnauthorized()) {
                ChapterAudioFailureModel.NOT_SIGNED_IN
            } else {
                ChapterAudioFailureModel.UNAVAILABLE
            }

            /*
             * Why: only the function call has a request timeout, and one that runs out reached a server
             * that may still be generating the chapter; a connection that never opens or stalls is offline.
             */
            is HttpRequestTimeoutException -> ChapterAudioFailureModel.UNAVAILABLE

            is HttpRequestException -> ChapterAudioFailureModel.NO_CONNECTION

            is IOException -> ChapterAudioFailureModel.NO_CONNECTION

            else -> ChapterAudioFailureModel.UNAVAILABLE
        }
        if (failure == ChapterAudioFailureModel.UNAVAILABLE && throwable !is RestException) {
            Logger.e(throwable) { "Could not get the chapter audio of $chapterKey" }
        } else {
            Logger.w(throwable) { "No chapter audio for $chapterKey: $failure" }
        }
        return failure
    }

    private fun isLimitReached(throwable: Throwable?): Boolean =
        throwable is RestException && toFailure(throwable) == ChapterAudioFailureModel.LIMIT_REACHED

    private fun toFailure(exception: RestException): ChapterAudioFailureModel {
        if (exception.isUnauthorized()) return ChapterAudioFailureModel.NOT_SIGNED_IN
        return when (exception.readBodyField(CODE_FIELD)) {
            VERSION_NOT_ENABLED_CODE -> ChapterAudioFailureModel.VERSION_NOT_ENABLED
            BUDGET_REACHED_CODE -> ChapterAudioFailureModel.BUDGET_REACHED
            LIMIT_REACHED_CODE -> ChapterAudioFailureModel.LIMIT_REACHED
            else -> ChapterAudioFailureModel.UNAVAILABLE
        }
    }

    private class ChapterLock {
        val mutex = Mutex()
        var holders = 0
    }

    private companion object {
        const val KEY_SEPARATOR = "/"
        const val PATH_SEPARATOR = "/"
        const val EXTENSION_SEPARATOR = "."
        const val FILE_NAME_SEPARATOR = "_"
        const val CODE_FIELD = "code"
        const val BUDGET_REACHED_CODE = "MONTHLY_BUDGET_REACHED"
        const val LIMIT_REACHED_CODE = "LISTENING_LIMIT_REACHED"
        const val VERSION_NOT_ENABLED_CODE = "VERSION_NOT_ENABLED"
    }
}
