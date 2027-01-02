package com.quare.bibleplanner.feature.applanguage.presentation.utils

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.core.content.edit
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLanguage
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import java.util.Locale

/*
 * Why: only a change recreates the activity, since applying the active language again (startup or a sync echo) would
 * loop. With none stored yet, the screens are in the language of the phone, so what they show decides, not the store.
 */
fun Context.applyAppLanguageLocale(language: Language) {
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val newTag = language.toLocaleTag()
    if (prefs.getString(KEY_APP_LANGUAGE, null) == newTag) return
    prefs.edit { putString(KEY_APP_LANGUAGE, newTag) }
    findActivity()
        ?.takeIf { activity -> !activity.isShowing(language) }
        ?.recreate()
}

/*
 * Why: the language code is compared too, since toLanguage reads every locale the app has no texts for as English, and
 * Android shows some of them in another language: a phone in Portuguese of Portugal gets the Brazilian texts.
 */
private fun ComponentActivity.isShowing(language: Language): Boolean {
    val shownLocale = resources.configuration.locales[0]
    return shownLocale.toLanguage() == language &&
        shownLocale.language == Locale.forLanguageTag(language.toLocaleTag()).language
}

private fun Context.findActivity(): ComponentActivity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is ComponentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

internal const val PREFS_NAME = "app_prefs"
internal const val KEY_APP_LANGUAGE = "app_language"
