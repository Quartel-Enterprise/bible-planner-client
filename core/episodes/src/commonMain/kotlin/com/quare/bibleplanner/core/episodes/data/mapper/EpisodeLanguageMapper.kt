package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

// Why: episodes name their languages with the same BCP 47 tags the app applies its own language with.
internal class EpisodeLanguageMapper {
    fun toTag(language: Language): String = language.toLocaleTag()

    fun fromTag(tag: String): Language? = tag.toLanguageOrNull()
}
