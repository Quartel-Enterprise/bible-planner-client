package com.quare.bibleplanner.core.covers.data.datasource

/*
 * Why: the texts kept in the app's private storage, by path ("v3/book-covers/ruth.json"). They are compressed: the 66
 * books in both shapes with their grey copies, and the series, take 46 MB as they come.
 */
internal interface CoverStore {
    // Why: null for a text that isn't there or can't be read, which then counts as never downloaded.
    suspend fun readTextOrNull(path: String): String?

    // Why: the text shows up whole or not at all, and a full storage throws.
    suspend fun writeText(
        path: String,
        text: String,
    )

    suspend fun delete(path: String)

    // Why: null keeps none.
    suspend fun deleteFoldersExcept(folder: String?)
}
