package com.quare.bibleplanner.core.chapterstudy.domain.usecase

fun interface SetStudyPaneOpen {
    suspend operator fun invoke(isOpen: Boolean)
}
