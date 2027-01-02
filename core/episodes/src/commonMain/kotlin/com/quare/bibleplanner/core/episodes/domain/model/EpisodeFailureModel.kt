package com.quare.bibleplanner.core.episodes.domain.model

enum class EpisodeFailureModel {
    NO_CONNECTION,

    // Why: the device has a network, but nobody answered, which may be the server's fault as well as the connection's.
    NO_ANSWER,
    SLOW_NETWORK,
    CAPTIVE_PORTAL,
    WRONG_CLOCK,

    // Why: the server answered that it is the one in trouble, unlike a refusal or a failure nobody can name.
    SERVER_TROUBLE,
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
        get() = when (this) {
            NO_CONNECTION, NO_ANSWER, SLOW_NETWORK, CAPTIVE_PORTAL, WRONG_CLOCK -> true
            LOGIN_REQUIRED, PRO_REQUIRED, NOT_FOUND, UNAVAILABLE, SERVER_TROUBLE, APP_CHECK_REJECTED -> false
        }
}
