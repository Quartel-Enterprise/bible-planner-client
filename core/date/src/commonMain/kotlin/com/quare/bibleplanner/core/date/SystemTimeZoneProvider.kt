package com.quare.bibleplanner.core.date

import kotlinx.datetime.TimeZone

internal class SystemTimeZoneProvider : TimeZoneProvider {
    override fun getTimeZone(): TimeZone = systemTimeZone
}
