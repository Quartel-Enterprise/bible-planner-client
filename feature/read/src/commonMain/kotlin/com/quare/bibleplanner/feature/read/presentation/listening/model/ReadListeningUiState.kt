package com.quare.bibleplanner.feature.read.presentation.listening.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.getListeningMinutes as estimateListeningMinutes

data class ReadListeningUiState(
    val isAvailable: Boolean,
    val speed: Float,
    val todayChapters: List<ChapterLocationModel>,
    val player: ListeningPlayerUiModel?,
    // Why: the player while the chapter holds the audio; an episode playing over it shows its own mini player instead.
    val miniPlayer: ListeningPlayerUiModel?,
    val finishOffer: ListeningFinishOfferUiModel?,
    // Why: null while the remembered choice is still being read.
    val sidePanel: ReaderSidePanel?,
) {
    // Why: the listen shortcut's estimate at the chosen speed, reachable from Swift without a file facade.
    fun getListeningMinutes(verseTexts: List<String>): Int = estimateListeningMinutes(
        verseTexts = verseTexts,
        speed = speed,
    )
}
