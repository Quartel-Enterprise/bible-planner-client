package com.quare.bibleplanner.core.episodes.domain.model

enum class EpisodeFailureModel {
    NO_CONNECTION,
    LOGIN_REQUIRED,
    PRO_REQUIRED,
    NOT_FOUND,
    UNAVAILABLE,

    /*
     * Why: Firebase App Check refused the request, so the app isn't the genuine one or its attestation failed; trying
     * again on another connection won't help.
     */
    APP_CHECK_REJECTED,
}
