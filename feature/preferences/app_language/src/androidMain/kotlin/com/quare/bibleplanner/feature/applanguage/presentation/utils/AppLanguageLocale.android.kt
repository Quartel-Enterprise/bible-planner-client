package com.quare.bibleplanner.feature.applanguage.presentation.utils

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.core.content.edit
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

/*
 * Why: guarded against the stored value so re-applying the active locale (startup or a
 * sync echo) does not cause an activity recreate loop.
 */
fun Context.applyAppLanguageLocale(language: Language) {
    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val currentTag = prefs.getString(KEY_APP_LANGUAGE, null)
    val newTag = language.toLocaleTag()
    if (currentTag == newTag) return
    prefs.edit { putString(KEY_APP_LANGUAGE, newTag) }
    if (currentTag != null) {
        findActivity()?.recreate()
    }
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
