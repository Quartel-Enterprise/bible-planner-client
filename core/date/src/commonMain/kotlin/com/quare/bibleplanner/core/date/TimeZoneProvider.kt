package com.quare.bibleplanner.core.date

import kotlinx.datetime.TimeZone

fun interface TimeZoneProvider {
    fun getTimeZone(): TimeZone
}
