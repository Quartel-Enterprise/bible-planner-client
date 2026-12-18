package com.quare.bibleplanner.android.feature.episodes.screenshots

// One text in each listing language, by its tag in locales.tsv.
internal fun createSampleTexts(
    english: String,
    portuguese: String,
    spanish: String,
): Map<String, String> = mapOf(
    "en-US" to english,
    "pt-BR" to portuguese,
    "es" to spanish,
)
