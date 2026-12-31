package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ListeningAccountStatusRemoteDataSource
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ListeningAccountStatusMapper
import com.quare.bibleplanner.core.chapterlistening.data.model.AccountStatusAnswerModel
import com.quare.bibleplanner.core.chapterlistening.data.model.ListeningUnlockRecordModel
import com.quare.bibleplanner.core.chapterlistening.data.model.ListeningUnlockRecordState
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the server counts the unlocks for the account, on any device; the ones stored here answer while it can't be
 * asked. They only count for the day and the account they were earned on, so they are stored with both, and read as
 * no unlock at all on another day or for another account.
 */
internal class ChapterListeningUnlockRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val remoteDataSource: ListeningAccountStatusRemoteDataSource,
    private val accountStatusMapper: ListeningAccountStatusMapper,
    private val dateProvider: ListeningDateProvider,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
) : ChapterListeningUnlockRepository {
    // Why: the person waits for this before anything plays; it covers a session renewal too, not only the call.
    private val accountAnswerTimeout: Duration = 5.seconds
    private val accountStatusMutex = Mutex()

    @Volatile
    private var lastAnswer: AccountStatusAnswerModel? = null
    private val unlockDateKey = stringPreferencesKey("listening_unlock_date")
    private val unlockedChaptersKey = stringSetPreferencesKey("listening_unlocked_chapters")
    private val unlimitedUserIdsKey = stringSetPreferencesKey("listening_unlimited_user_ids")

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> = loadTodayRecords()
        .filterNot { record -> record.state == ListeningUnlockRecordState.GIVEN_BACK }
        .map(::toUnlock)

    override suspend fun loadIsUnlimitedToday(): Boolean = getAuthenticatedUserId() in loadToday(unlimitedUserIdsKey)

    override suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ) {
        updateRecords { records ->
            records.filterNot { record -> record.chapter == chapter } + ListeningUnlockRecordModel(
                chapter = chapter,
                source = source,
                state = ListeningUnlockRecordState.UNLOCKED,
            )
        }
    }

    override suspend fun confirmUnlock(chapter: ChapterLocationModel) {
        updateRecord(chapter) { record -> record.copy(state = ListeningUnlockRecordState.KNOWN_BY_ACCOUNT) }
    }

    override suspend fun markUnlockPlayed(chapter: ChapterLocationModel) {
        updateRecord(chapter) { record ->
            if (record.state == ListeningUnlockRecordState.KNOWN_BY_ACCOUNT) {
                record
            } else {
                record.copy(state = ListeningUnlockRecordState.PLAYED)
            }
        }
    }

    override suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel) {
        updateRecord(chapter) { record ->
            val isUnplayedFreeUnlock = record.source == ListeningUnlockSource.FREE &&
                record.state == ListeningUnlockRecordState.UNLOCKED
            if (isUnplayedFreeUnlock) record.copy(state = ListeningUnlockRecordState.GIVEN_BACK) else record
        }
    }

    override suspend fun reclaimUnlock(chapter: ChapterLocationModel) {
        updateRecord(chapter) { record ->
            if (record.state == ListeningUnlockRecordState.GIVEN_BACK) {
                record.copy(state = ListeningUnlockRecordState.UNLOCKED)
            } else {
                record
            }
        }
    }

    override suspend fun removeUnlock(chapter: ChapterLocationModel) {
        updateRecords { records -> records.filterNot { record -> record.chapter == chapter } }
        // Why: an unlock is dropped when the server refuses it, which it never does to an unlimited account.
        saveUnlimited(false)
    }

    // Why: a player that opens asks for the access and for Pro at once, and whoever waited takes the same answer.
    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? {
        val userId = getAuthenticatedUserId() ?: return null
        val answerBefore = lastAnswer
        return accountStatusMutex
            .withLock {
                lastAnswer?.takeIf { answer -> answer !== answerBefore && answer.userId == userId }
                    ?: AccountStatusAnswerModel(
                        userId = userId,
                        status = fetchServerStatus(userId),
                    ).also { answer -> lastAnswer = answer }
            }.status
    }

    private suspend fun fetchServerStatus(userId: String): ListeningDayStatusModel? {
        val date = dateProvider.today
        val status = suspendRunCatching {
            withTimeoutOrNull(accountAnswerTimeout) {
                remoteDataSource.fetchStatus(ListeningAccountStatusRequestDto(dateProvider.utcOffsetMinutes))
            }
        }.onFailure { throwable ->
            Logger.w(throwable) { "Could not ask the server for today's listening unlocks" }
        }.getOrNull() ?: return null
        // Why: an answer that arrives after a sign-out, a switch of account or midnight is about someone else's day.
        if (getAuthenticatedUserId() != userId || dateProvider.today != date) return null
        suspendRunCatching {
            saveAccountUnlocks(accountStatusMapper.mapUnlocks(status))
            saveUnlimited(status.isUnlimited)
        }.onFailure { throwable -> Logger.e(throwable) { "Could not save the account's listening unlocks" } }
        return accountStatusMapper.mapStatus(status)
    }

    private suspend fun loadTodayRecords(): List<ListeningUnlockRecordModel> {
        val userId = getAuthenticatedUserId()
        return loadToday(unlockedChaptersKey)
            .filter { key ->
                isOwnedBy(
                    key = key,
                    userId = userId,
                )
            }.mapNotNull(::toRecordOrNull)
    }

    private suspend fun loadToday(key: Preferences.Key<Set<String>>): Set<String> {
        val preferences = dataStore.data.first()
        return if (preferences[unlockDateKey] == dateProvider.today.toString()) {
            preferences[key].orEmpty()
        } else {
            emptySet()
        }
    }

    /*
     * Why: an unlock is only ever added here, since the account never takes one back during the day. One the server
     * wasn't told about yet, or confirmed while this answer was on its way, is missing from it and must stay.
     */
    private suspend fun saveAccountUnlocks(accountUnlocks: List<ListeningUnlockModel>) {
        val accountChapters = accountUnlocks.map { unlock -> unlock.chapter }.toSet()
        updateRecords { records ->
            accountUnlocks.map(::toAccountRecord) + records.filterNot { record -> record.chapter in accountChapters }
        }
    }

    // Why: the server may know of a subscription before this device does, and what runs by itself never asks it.
    private suspend fun saveUnlimited(isUnlimited: Boolean) {
        updateToday { preferences, userId ->
            val otherUserIds = preferences[unlimitedUserIdsKey].orEmpty() - userId
            preferences[unlimitedUserIdsKey] = if (isUnlimited) otherUserIds + userId else otherUserIds
        }
    }

    private suspend fun updateRecord(
        chapter: ChapterLocationModel,
        transform: (ListeningUnlockRecordModel) -> ListeningUnlockRecordModel,
    ) {
        // Why: a Pro user's chapter has no record, so playing one costs a read and no write.
        if (loadTodayRecords().none { record -> record.chapter == chapter }) return
        updateRecords { records ->
            records.map { record -> if (record.chapter == chapter) transform(record) else record }
        }
    }

    private suspend fun updateRecords(
        transform: (List<ListeningUnlockRecordModel>) -> List<ListeningUnlockRecordModel>,
    ) {
        updateToday { preferences, userId ->
            // Why: an unlock of another account may not have reached the server yet, so it waits for that account here.
            val (ownKeys, otherKeys) = preferences[unlockedChaptersKey].orEmpty().partition { key ->
                isOwnedBy(
                    key = key,
                    userId = userId,
                )
            }
            val ownRecords = transform(ownKeys.mapNotNull(::toRecordOrNull))
            preferences[unlockedChaptersKey] = otherKeys.toSet() + ownRecords.map { record ->
                toKey(
                    record = record,
                    userId = userId,
                )
            }
        }
    }

    private suspend fun updateToday(update: (preferences: MutablePreferences, userId: String) -> Unit) {
        val date = dateProvider.today.toString()
        // Why: an unlock stored without its account would be adopted by whoever signs in next.
        val userId = getAuthenticatedUserId() ?: return
        dataStore.edit { preferences ->
            if (preferences[unlockDateKey] != date) {
                preferences[unlockDateKey] = date
                preferences -= unlockedChaptersKey
                preferences -= unlimitedUserIdsKey
            }
            update(preferences, userId)
        }
    }

    // Why: a record from before the account was stored with it has no owner, and was earned by whoever is signed in.
    private fun isOwnedBy(
        key: String,
        userId: String?,
    ): Boolean {
        val owner = key.split(SEPARATOR).getOrNull(4)
        return owner == null || owner == userId
    }

    private fun toUnlock(record: ListeningUnlockRecordModel): ListeningUnlockModel = ListeningUnlockModel(
        chapter = record.chapter,
        source = record.source,
        isKnownByAccount = record.state == ListeningUnlockRecordState.KNOWN_BY_ACCOUNT,
    )

    private fun toAccountRecord(unlock: ListeningUnlockModel): ListeningUnlockRecordModel = ListeningUnlockRecordModel(
        chapter = unlock.chapter,
        source = unlock.source,
        state = ListeningUnlockRecordState.KNOWN_BY_ACCOUNT,
    )

    private fun toKey(
        record: ListeningUnlockRecordModel,
        userId: String,
    ): String = listOf(
        record.chapter.bookId.name,
        record.chapter.chapterNumber.toString(),
        record.source.key,
        record.state.key,
        userId,
    ).joinToString(SEPARATOR)

    /*
     * Why: the versions before the shared free chapter stored only the book and the chapter. They offered the video
     * first, and the free chapter may be spent on another device, so taking it for free could waste a watched video.
     */
    private fun toRecordOrNull(key: String): ListeningUnlockRecordModel? {
        val parts = key.split(SEPARATOR)
        val bookId = BookId.entries.find { it.name == parts.firstOrNull() } ?: return null
        val chapterNumber = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return ListeningUnlockRecordModel(
            chapter = ChapterLocationModel(
                bookId = bookId,
                chapterNumber = chapterNumber,
            ),
            source = ListeningUnlockSource.entries.find { source -> source.key == parts.getOrNull(2) }
                ?: ListeningUnlockSource.REWARDED,
            state = ListeningUnlockRecordState.entries.find { state -> state.key == parts.getOrNull(3) }
                ?: ListeningUnlockRecordState.UNLOCKED,
        )
    }

    private companion object {
        const val SEPARATOR = ":"
    }
}
