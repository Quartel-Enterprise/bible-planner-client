package com.quare.bibleplanner.android.feature.subscriptiondetails

import android.content.Context
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Why: a snackbar's text is built outside composition, where rememberMediumDateLabel can't run.
internal fun Context.formatMediumDate(date: LocalDateTime): String = DateTimeFormatter
    .ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(resources.configuration.locales[0])
    .format(date.date.toJavaLocalDate())
