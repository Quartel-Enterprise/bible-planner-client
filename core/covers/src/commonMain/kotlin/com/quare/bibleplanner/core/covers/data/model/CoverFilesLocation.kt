package com.quare.bibleplanner.core.covers.data.model

/*
 * Why: where one version of the files is. The grant opens them for a while, and is null where they need none; so is
 * the end of it.
 */
internal data class CoverFilesLocation(
    val version: String,
    val baseUrl: String,
    val grant: String?,
    val expiresAtEpochMillis: Long?,
)
