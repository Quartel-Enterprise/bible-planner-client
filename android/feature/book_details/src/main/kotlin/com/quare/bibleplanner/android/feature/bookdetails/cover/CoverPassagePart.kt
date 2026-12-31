package com.quare.bibleplanner.android.feature.bookdetails.cover

/*
 * Why: a piece of the line "Inspired by Ruth 1:1, 2:2 and 3:3". A link has the reference it opens, and in suffix the
 * comma that belongs right after it.
 */
internal data class CoverPassagePart(
    val text: String,
    val suffix: String,
    val reference: String?,
)
