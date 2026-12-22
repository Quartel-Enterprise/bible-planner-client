package com.quare.bibleplanner.core.date

import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

/*
 * Why: the one place that names the source of time zone data, so the app can move to another
 * TimeZoneContext (the bundled database, for instance) without touching its callers. Read on every
 * use: the device's time zone can change while the app runs.
 */
val systemTimeZone: TimeZone
    get() = TimeZoneContext.System.currentTimeZone()
