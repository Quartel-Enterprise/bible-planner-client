package com.quare.bibleplanner.core.watch.presentation.version

import com.quare.bibleplanner.core.utils.locale.Language

data class WatchBibleVersionGroupModel(
    val language: Language,
    val versions: List<WatchBibleVersionModel>,
)
