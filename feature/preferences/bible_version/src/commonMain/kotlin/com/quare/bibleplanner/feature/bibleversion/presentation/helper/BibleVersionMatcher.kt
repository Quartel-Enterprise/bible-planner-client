package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.utils.removeAccents
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters

internal class BibleVersionMatcher {
    fun matches(
        bible: BibleModel,
        filters: BibleVersionFilters,
    ): Boolean = matchesLanguage(bible, filters) &&
        matchesDownload(bible, filters) &&
        matchesQuery(bible, filters.query)

    private fun matchesLanguage(
        bible: BibleModel,
        filters: BibleVersionFilters,
    ): Boolean = filters.language == null || bible.version.language == filters.language

    private fun matchesDownload(
        bible: BibleModel,
        filters: BibleVersionFilters,
    ): Boolean = !filters.isDownloadedOnly || bible.downloadStatus == DownloadStatusModel.Downloaded

    // Why: every word typed must appear in the name or the abbreviation, so "almeida fiel" finds ACF.
    private fun matchesQuery(
        bible: BibleModel,
        query: String,
    ): Boolean {
        val words = query.normalized().split(whitespace).filter(String::isNotEmpty)
        if (words.isEmpty()) return true
        val searchable = "${bible.version.name} ${bible.version.id}".normalized()
        return words.all(searchable::contains)
    }

    private fun String.normalized(): String = removeAccents().lowercase()

    private companion object {
        val whitespace = Regex("\\s+")
    }
}
