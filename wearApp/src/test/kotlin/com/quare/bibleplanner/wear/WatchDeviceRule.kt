package com.quare.bibleplanner.wear

import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/*
 * Why: draws a test on another watch and language than WearScreenTest's own. It has to run before the compose rule
 * (order = Rule.DEFAULT_ORDER - 1), which starts its activity with the qualifiers it finds.
 */
internal class WatchDeviceRule(
    private val languageTag: String,
    private val screenQualifiers: String,
) : TestWatcher() {
    private val defaultLocale = Locale.getDefault()

    override fun starting(description: Description) {
        RuntimeEnvironment.setQualifiers("b+${languageTag.replace('-', '+')}-$screenQualifiers")
        // Why: the books' names follow the JVM's language, which the qualifiers don't change.
        Locale.setDefault(Locale.forLanguageTag(languageTag))
    }

    override fun finished(description: Description) {
        Locale.setDefault(defaultLocale)
    }
}
