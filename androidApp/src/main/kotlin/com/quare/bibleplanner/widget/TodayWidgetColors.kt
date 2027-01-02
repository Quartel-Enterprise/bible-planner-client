package com.quare.bibleplanner.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import com.quare.bibleplanner.android.designsystem.theme.getColorScheme
import com.quare.bibleplanner.core.model.theme.Theme

/*
 * Why: the theme picked in the app wins over the system's, so the two schemes are the same one unless it follows the
 * system. Then the launcher picks between them by itself when the system changes, with the app closed.
 */
internal fun TodayWidgetLook.toColorProviders(context: Context): ColorProviders = ColorProviders(
    light = toColorScheme(
        context = context,
        isDark = theme == Theme.DARK,
    ),
    dark = toColorScheme(
        context = context,
        isDark = theme != Theme.LIGHT,
    ),
)

private fun TodayWidgetLook.toColorScheme(
    context: Context,
    isDark: Boolean,
): ColorScheme = when {
    !isDynamic || Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> getColorScheme(
        isDarkTheme = isDark,
        contrastType = contrastType,
    )

    isDark -> dynamicDarkColorScheme(context)

    else -> dynamicLightColorScheme(context)
}
