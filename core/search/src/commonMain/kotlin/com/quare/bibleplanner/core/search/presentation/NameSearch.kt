package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.domain.usecase.MatchNames

/*
 * Why: the name search every searchable list shares (books, series, Bible versions): a typo still finds its closest
 * name, and a tapped suggestion ("Jó") shows that item, not every name containing "jo", until the search text
 * changes again. It holds the pinned suggestion, so each ViewModel gets its own.
 */
open class NameSearch<K : Any>(
    private val matchNames: MatchNames,
) {
    private var pinnedId: K? = null

    fun pin(id: K) {
        pinnedId = id
    }

    fun unpin() {
        pinnedId = null
    }

    // Why: names' order breaks ties between names just as close, so the list's own order decides the correction.
    open fun search(
        query: String,
        names: Map<K, String>,
    ): NameSearchResult<K> {
        val result = matchNames(
            query = query,
            names = names,
        )
        val pinnedName = pinnedId?.let(names::get)?.takeIf { name -> name == query }
        if (pinnedName == null) {
            /*
             * Why: other text than the tapped name ends the pin, so typing that name again later searches it anew;
             * a filter that only hides the pinned item keeps it, for when the filter is turned off.
             */
            if (pinnedId in names) pinnedId = null
            return NameSearchResult(
                ids = result.ids.toSet(),
                correction = result.correction,
                pinnedName = null,
                searchedText = result.searchedText,
            )
        }
        return NameSearchResult(
            ids = names.filterValues { name -> name == pinnedName || name.endsWith(" $pinnedName") }.keys,
            correction = null,
            pinnedName = pinnedName,
            searchedText = result.searchedText,
        )
    }
}
