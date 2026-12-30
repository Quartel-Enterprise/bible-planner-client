package com.quare.bibleplanner.core.provider.appcheck.domain.model

// Why: what a development build proves itself with where Firebase has no App Check SDK. It never ships.
data class AppCheckDebugConfig(
    val appId: String,
    val apiKey: String,
    val debugToken: String,
) {
    // Why: the API key and the debug token are secrets, so a config that reaches a log or an error shows neither.
    override fun toString(): String = "AppCheckDebugConfig(appId=$appId)"

    companion object {
        // Why: null when one value is missing or blank, since Firebase refuses an exchange without all three.
        fun ofOrNull(
            appId: String?,
            apiKey: String?,
            debugToken: String?,
        ): AppCheckDebugConfig? = AppCheckDebugConfig(
            appId = appId.trimmedOrNull() ?: return null,
            apiKey = apiKey.trimmedOrNull() ?: return null,
            debugToken = debugToken.trimmedOrNull() ?: return null,
        )

        private fun String?.trimmedOrNull(): String? = this?.trim()?.takeIf(String::isNotEmpty)
    }
}
