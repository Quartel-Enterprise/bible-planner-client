package com.bibleplanner.buildlogic

import org.gradle.api.Project
import java.util.Properties

private const val APP_CHECK_DEBUG_TOKEN_KEY = "APP_CHECK_DEBUG_TOKEN"

/*
 * The one App Check debug token every debug build sends (docs/getting-started.md), so a new emulator needs no new
 * registration: APP_CHECK_DEBUG_TOKEN from the environment, else from local.properties, where the Apple apps read it
 * too. Empty without it, and the debug provider then makes a token per install.
 */
fun Project.loadAppCheckDebugToken(): String = providers
    .environmentVariable(APP_CHECK_DEBUG_TOKEN_KEY)
    // Why: an empty variable (a CI secret a fork doesn't get) falls back to local.properties, as on the Apple apps.
    .filter { token -> token.isNotBlank() }
    .orElse(
        providers
            .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
            .asText
            .map { text ->
                Properties().apply { load(text.reader()) }.getProperty(APP_CHECK_DEBUG_TOKEN_KEY).orEmpty()
            },
    ).getOrElse("")
    .trim()
