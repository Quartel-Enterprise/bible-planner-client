package com.quare.bibleplanner.core.chapterlistening.domain.audio

// Why: chapter listening and episodes share one player and one system media session, owned by one at a time.
enum class ListeningAudioOwner {
    CHAPTER,
    EPISODE,
}
