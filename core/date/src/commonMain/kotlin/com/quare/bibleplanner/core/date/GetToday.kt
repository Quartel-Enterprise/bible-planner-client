package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate

fun interface GetToday {
    operator fun invoke(): LocalDate
}
