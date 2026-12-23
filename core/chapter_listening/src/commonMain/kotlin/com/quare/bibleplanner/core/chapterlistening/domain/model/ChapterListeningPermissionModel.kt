package com.quare.bibleplanner.core.chapterlistening.domain.model

sealed interface ChapterListeningPermissionModel {
    data object Allowed : ChapterListeningPermissionModel

    data class Blocked(
        val reason: ChapterListeningBlockReason,
    ) : ChapterListeningPermissionModel
}
