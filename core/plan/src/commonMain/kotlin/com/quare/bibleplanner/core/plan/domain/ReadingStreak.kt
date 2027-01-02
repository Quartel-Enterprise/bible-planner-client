package com.quare.bibleplanner.core.plan.domain

import com.quare.bibleplanner.core.model.plan.DayModel

/*
 * Why: the streak is the run of read days from the plan start up to the first unread one, so
 * reading ahead past a gap never counts.
 */
val List<DayModel>.readingStreak: Int
    get() = indexOfFirst { !it.isRead }.takeIf { it >= 0 } ?: size
