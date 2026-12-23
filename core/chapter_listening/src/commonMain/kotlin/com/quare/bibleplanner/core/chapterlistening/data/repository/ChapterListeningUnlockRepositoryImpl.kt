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

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> {
        val userId = getAuthenticatedUserId()
        return loadToday(unlockedChaptersKey)
            .filter { key ->
                isOwnedBy(
                    key = key,
                    userId = userId,
                )
            }.mapNotNull(::toUnlockOrNull)
    }

    override suspend fun loadIsUnlimitedToday(): Boolean = getAuthenticatedUserId() in loadToday(unlimitedUserIdsKey)

    override suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ) {
        updateUnlocks { unlocks ->
            unlocks.filterNot { unlock -> unlock.chapter == chapter } + ListeningUnlockModel(
                chapter = chapter,
                source = source,
                isKnownByAccount = false,
            )
        }
    }

    override suspend fun confirmUnlock(chapter: ChapterLocationModel) {
        updateUnlocks { unlocks ->
            unlocks.map { unlock ->
                if (unlock.chapter == chapter) unlock.copy(isKnownByAccount = true) else unlock
            }
        }
    }

    override suspend fun removeUnlock(chapter: ChapterLocationModel) {
        updateUnlocks { unlocks -> unlocks.filterNot { unlock -> unlock.chapter == chapter } }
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
        updateUnlocks { unlocks ->
            accountUnlocks + unlocks.filterNot { unlock -> unlock.chapter in accountChapters }
        }
    }

    // Why: the server may know of a subscription before this device does, and what runs by itself never asks it.
    private suspend fun saveUnlimited(isUnlimited: Boolean) {
        updateToday { preferences, userId ->
            val otherUserIds = preferences[unlimitedUserIdsKey].orEmpty() - userId
            preferences[unlimitedUserIdsKey] = if (isUnlimited) otherUserIds + userId else otherUserIds
        }
    }

    private suspend fun updateUnlocks(transform: (List<ListeningUnlockModel>) -> List<ListeningUnlockModel>) {
        updateToday { preferences, userId ->
            // Why: an unlock of another account may not have reached the server yet, so it waits for that account here.
            val (ownKeys, otherKeys) = preferences[unlockedChaptersKey].orEmpty().partition { key ->
                isOwnedBy(
                    key = key,
                    userId = userId,
                )
            }
            val ownUnlocks = transform(ownKeys.mapNotNull(::toUnlockOrNull))
            preferences[unlockedChaptersKey] = otherKeys.toSet() + ownUnlocks.map { unlock ->
                toKey(
                    unlock = unlock,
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

    private fun toKey(
        unlock: ListeningUnlockModel,
        userId: String,
    ): String = listOf(
        unlock.chapter.bookId.name,
        unlock.chapter.chapterNumber.toString(),
        unlock.source.key,
        if (unlock.isKnownByAccount) KNOWN_BY_ACCOUNT else KNOWN_BY_DEVICE,
        userId,
    ).joinToString(SEPARATOR)

    /*
     * Why: the versions before the shared free chapter stored only the book and the chapter. They offered the video
     * first, and the free chapter may be spent on another device, so taking it for free could waste a watched video.
     */
    private fun toUnlockOrNull(key: String): ListeningUnlockModel? {
        val parts = key.split(SEPARATOR)
        val bookId = BookId.entries.find { it.name == parts.firstOrNull() } ?: return null
        val chapterNumber = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return ListeningUnlockModel(
            chapter = ChapterLocationModel(
                bookId = bookId,
                chapterNumber = chapterNumber,
            ),
            source = ListeningUnlockSource.entries.find { source -> source.key == parts.getOrNull(2) }
                ?: ListeningUnlockSource.REWARDED,
            isKnownByAccount = parts.getOrNull(3) == KNOWN_BY_ACCOUNT,
        )
    }

    private companion object {
        const val SEPARATOR = ":"
        const val KNOWN_BY_ACCOUNT = "account"
        const val KNOWN_BY_DEVICE = "device"
    }
}
