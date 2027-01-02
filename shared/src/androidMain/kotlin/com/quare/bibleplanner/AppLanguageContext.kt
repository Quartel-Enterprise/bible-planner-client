package com.quare.bibleplanner

import android.content.Context
import android.content.res.Configuration
import com.quare.bibleplanner.feature.applanguage.presentation.utils.APP_LANGUAGE_KEY
import com.quare.bibleplanner.feature.applanguage.presentation.utils.APP_LANGUAGE_PREFERENCES
import java.util.Locale

/*
 * Why: the language chosen in the app, which the system doesn't know; a process a broadcast started has the
 * system's until this is asked. The default locale changes with it, since the names of the books are looked up by it.
 */
fun Context.withAppLanguage(): Context {
    val localeTag =
        getSharedPreferences(APP_LANGUAGE_PREFERENCES, Context.MODE_PRIVATE).getString(APP_LANGUAGE_KEY, null)
            ?: return this
    val locale = Locale.forLanguageTag(localeTag)
    // Why: a download asks for this at each text, from its own thread, and other threads read the default meanwhile.
    if (Locale.getDefault() != locale) Locale.setDefault(locale)
    return withLocale(locale)
}

/*
 * Why: only the locale is overridden. A copy of the whole configuration would pin the orientation and the
 * screen size the activity started with, which it now keeps through a rotation and Picture-in-Picture.
 */
fun Context.withLocale(locale: Locale): Context {
    val config = Configuration()
    config.setLocale(locale)
    return createConfigurationContext(config)
}
