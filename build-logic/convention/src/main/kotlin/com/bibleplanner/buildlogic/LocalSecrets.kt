package com.bibleplanner.buildlogic

import org.gradle.api.Project
import java.util.Properties

private const val APP_CHECK_DEBUG_TOKEN_KEY = "APP_CHECK_DEBUG_TOKEN"
private const val DEV_SIGN_IN_SECRET_KEY = "DEV_SIGN_IN_SECRET"

/*
 * The one App Check debug token every debug build sends (docs/getting-started.md), so a new emulator needs no new
 * registration: APP_CHECK_DEBUG_TOKEN from the environment, else from local.properties, where the Apple apps read it
 * too. Empty without it, and the debug provider then makes a token per install.
 */
fun Project.loadAppCheckDebugToken(): String = loadLocalSecret(APP_CHECK_DEBUG_TOKEN_KEY)

/*
 * The secret a debug build signs in to a test account with (docs/getting-started.md), read as the token above is.
 * Empty without it, and the build then offers no test account.
 */
fun Project.loadDevSignInSecret(): String = loadLocalSecret(DEV_SIGN_IN_SECRET_KEY)

private fun Project.loadLocalSecret(key: String): String = providers
    .environmentVariable(key)
    // Why: an empty variable (a CI secret a fork doesn't get) falls back to local.properties, as on the Apple apps.
    .filter { value -> value.isNotBlank() }
    .orElse(
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .map { text ->
                Properties().apply { load(text.reader()) }.getProperty(key).orEmpty()
            },
    ).getOrElse("")
    .trim()
