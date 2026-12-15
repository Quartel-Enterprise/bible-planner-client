package com.quare.bibleplanner.android.designsystem.date

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.TextStyle
import java.util.Locale

// Why: the day reading complete dialog and the reader's banner name a plan day the same way ("December 5").
@Composable
fun rememberPlanDayLabel(
    date: LocalDate,
    language: Language,
): String {
    val monthName = remember(date, language) { date.toMonthName(language) }
    return stringResource(
        R.string.day_reading_complete_day_label,
        date.day,
        monthName,
    )
}

/*
 * Why: a device in a language the app doesn't translate (French, pt-PT) shows the English strings, so the month
 * must follow the app's Language rather than the configuration locale, or it reads "Janvier 5".
 */
private fun LocalDate.toMonthName(language: Language): String {
    val locale = Locale.forLanguageTag(language.toLocaleTag())
    val rawMonthName = toJavaLocalDate().month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
    return if (language == Language.ENGLISH) {
        rawMonthName.replaceFirstChar { char -> char.titlecase(locale) }
    } else {
        rawMonthName.lowercase(locale)
    }
}
