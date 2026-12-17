package com.quare.bibleplanner.feature.bibleversion.presentation.helper

import com.quare.bibleplanner.core.utils.locale.Language

internal data class MatchedVersion(
    val id: String,
    val name: String,
    val language: Language,
    val isDownloaded: Boolean,
)
