package com.quare.bibleplanner.core.episodes.data.datasource

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.episodes.data.model.KeptEpisodeVoteModel

/*
 * Why: on the device rather than in memory, so a vote tapped signed out outlives the web's sign-in, which reloads the
 * page. One vote at a time: a later tap replaces it.
 */
internal class KeptEpisodeVoteStore(
    private val dataStore: DataStore<Preferences>,
) {
    private val bookKey = stringPreferencesKey("kept_episode_vote_book")
    private val episodeKey = intPreferencesKey("kept_episode_vote_episode")
    private val voteKey = stringPreferencesKey("kept_episode_vote_value")
    private val languageKey = stringPreferencesKey("kept_episode_vote_language")
    private val tappedAtKey = longPreferencesKey("kept_episode_vote_tapped_at")

    suspend fun keep(vote: KeptEpisodeVoteModel) {
        dataStore.edit { preferences ->
            preferences[bookKey] = vote.book
            preferences[episodeKey] = vote.episode
            if (vote.vote == null) preferences.remove(voteKey) else preferences[voteKey] = vote.vote
            preferences[languageKey] = vote.languageTag
            preferences[tappedAtKey] = vote.tappedAtMillis
        }
    }

    // Why: handed out once, read and cleared in one edit, so a tap kept meanwhile isn't wiped unread.
    suspend fun takeOrNull(): KeptEpisodeVoteModel? {
        var taken: KeptEpisodeVoteModel? = null
        dataStore.edit { preferences ->
            taken = preferences.toKeptVoteOrNull()
            preferences.remove(bookKey)
            preferences.remove(episodeKey)
            preferences.remove(voteKey)
            preferences.remove(languageKey)
            preferences.remove(tappedAtKey)
        }
        return taken
    }

    private fun Preferences.toKeptVoteOrNull(): KeptEpisodeVoteModel? = KeptEpisodeVoteModel(
        book = this[bookKey] ?: return null,
        episode = this[episodeKey] ?: return null,
        vote = this[voteKey],
        languageTag = this[languageKey] ?: return null,
        tappedAtMillis = this[tappedAtKey] ?: return null,
    )
}
