package com.quare.bibleplanner.core.episodes.domain.model

enum class EpisodeFailureModel {
    NO_CONNECTION,

    // Why: the device has a network, but nobody answered, which may be the server's fault as well as the connection's.
    NO_ANSWER,
    LOGIN_REQUIRED,
    PRO_REQUIRED,
    NOT_FOUND,
    UNAVAILABLE,

    /*
     * Why: Firebase App Check refused the request, so the app isn't the genuine one or its attestation failed; trying
     * again on another connection won't help.
     */
    APP_CHECK_REJECTED,
    ;

    // Why: both clear up by themselves, so what was under way waits for the connection instead of starting over.
    val isConnectionLost: Boolean
        get() = this == NO_CONNECTION || this == NO_ANSWER
}
