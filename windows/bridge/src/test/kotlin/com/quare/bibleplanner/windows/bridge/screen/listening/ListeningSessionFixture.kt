package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningWordTarget
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState

// Why: the session every contract file of listening carries.
internal val listeningSession = ListeningSessionState(
    bookId = "GEN",
    chapterNumber = 3,
    verseNumber = 4,
    verseText = "A verse",
    word = ListeningWordState(
        target = ListeningWordTarget.VERSE,
        start = 2,
        end = 7,
    ),
    verseIndex = 3,
    verseCount = 24,
    status = ListeningStatusModel.PLAYING,
    progress = 0.5f,
    elapsed = "1:05",
    remaining = "2:10",
    total = "3:15",
    versionId = "nvi-id",
    version = "NVI",
    day = ListeningDayState(
        chapter = 2,
        chapterCount = 3,
    ),
    lockedChapter = ChapterLinkState(
        bookId = "GEN",
        chapterNumber = 4,
    ),
)
