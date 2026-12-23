package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ListeningAccountStatusRemoteDataSource
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ListeningAccountStatusMapper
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
import kotlinx.coroutines.withTimeoutOrNull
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
    private val unlockDateKey = stringPreferencesKey("listening_unlock_date")
    private val unlockUserIdKey = stringPreferencesKey("listening_unlock_user_id")
    private val unlockedChaptersKey = stringSetPreferencesKey("listening_unlocked_chapters")

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> = readUnlocks(
        preferences = dataStore.data.first(),
        date = dateProvider.today.toString(),
        userId = getAuthenticatedUserId(),
    )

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
    }

    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? {
        val userId = getAuthenticatedUserId() ?: return null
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
        suspendRunCatching { saveAccountUnlocks(accountStatusMapper.mapUnlocks(status)) }
            .onFailure { throwable -> Logger.e(throwable) { "Could not save the account's listening unlocks" } }
        return accountStatusMapper.mapStatus(status)
    }

    // Why: an unlock the server wasn't told about yet is kept, so playing it still tells the account.
    private suspend fun saveAccountUnlocks(accountUnlocks: List<ListeningUnlockModel>) {
        val accountChapters = accountUnlocks.map { unlock -> unlock.chapter }.toSet()
        updateUnlocks { unlocks ->
            accountUnlocks + unlocks.filter { unlock ->
                !unlock.isKnownByAccount && unlock.chapter !in accountChapters
            }
        }
    }

    private suspend fun updateUnlocks(transform: (List<ListeningUnlockModel>) -> List<ListeningUnlockModel>) {
        val date = dateProvider.today.toString()
        // Why: an unlock stored without its account would be adopted by whoever signs in next.
        val userId = getAuthenticatedUserId() ?: return
        dataStore.edit { preferences ->
            val unlocks = readUnlocks(
                preferences = preferences,
                date = date,
                userId = userId,
            )
            preferences[unlockDateKey] = date
            preferences[unlockUserIdKey] = userId
            preferences[unlockedChaptersKey] = transform(unlocks).map(::toKey).toSet()
        }
    }

    // Why: a record from before the account was stored with it has no owner, and was earned by whoever is signed in.
    private fun readUnlocks(
        preferences: Preferences,
        date: String,
        userId: String?,
    ): List<ListeningUnlockModel> {
        val storedUserId = preferences[unlockUserIdKey]
        if (preferences[unlockDateKey] != date) return emptyList()
        if (storedUserId != null && storedUserId != userId) return emptyList()
        return preferences[unlockedChaptersKey].orEmpty().mapNotNull(::toUnlockOrNull)
    }

    private fun toKey(unlock: ListeningUnlockModel): String = listOfNotNull(
        unlock.chapter.bookId.name,
        unlock.chapter.chapterNumber.toString(),
        unlock.source.key,
        KNOWN_BY_ACCOUNT.takeIf { unlock.isKnownByAccount },
    ).joinToString(SEPARATOR)

    // Why: the versions before the shared free chapter stored only the book and the chapter.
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
                ?: ListeningUnlockSource.FREE,
            isKnownByAccount = parts.getOrNull(3) == KNOWN_BY_ACCOUNT,
        )
    }

    private companion object {
        const val SEPARATOR = ":"
        const val KNOWN_BY_ACCOUNT = "account"
    }
}
