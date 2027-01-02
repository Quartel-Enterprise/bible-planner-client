package com.quare.bibleplanner.feature.login.presentation

/*
 * Why: STARTED when the starter started the sign-in itself, IN_UI when only the login sheet's composition can (native),
 * CANCELED when the person gave up on the provider's page, which is no failure.
 */
enum class SignInStart {
    STARTED,
    IN_UI,
    CANCELED,
}
