package com.quare.bibleplanner.core.date

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.TimeZone

// Why: a platform's signal says only that the zone changed, and a collector needs the zone it starts in too.
internal fun Flow<Unit>.toSystemTimeZone(): Flow<TimeZone> = onStart { emit(Unit) }.map { systemTimeZone }
