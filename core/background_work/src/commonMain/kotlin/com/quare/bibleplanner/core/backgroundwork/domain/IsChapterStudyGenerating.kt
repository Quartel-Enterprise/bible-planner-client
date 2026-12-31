package com.quare.bibleplanner.core.backgroundwork.domain

fun interface IsChapterStudyGenerating {
    operator fun invoke(): Boolean
}
