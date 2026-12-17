package com.quare.bibleplanner.core.search.domain.usecase

import com.quare.bibleplanner.core.search.domain.model.NameMatchResult

/*
 * Why: a misspelled name used to find nothing; when no name contains the query, the closest name's items are returned
 * instead, tolerating a letter swapped, missing, extra or that sounds alike. Books, series and Bible versions search
 * their names alike, so the items are keyed by whatever identifies them. Ties go to the first in names' order.
 * Its method is generic, which a fun interface can't have, so it stays a plain interface.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface MatchNames {
    operator fun <K : Any> invoke(
        query: String,
        names: Map<K, String>,
    ): NameMatchResult<K>
}
