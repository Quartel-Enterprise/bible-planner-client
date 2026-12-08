package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: each UI words the continue button after it: "Continue · Ep. 3", "Start · Ep. 1" or "Listen again".
enum class ContinueEpisodeKind {
    CONTINUE,
    START,
    LISTEN_AGAIN,
}
