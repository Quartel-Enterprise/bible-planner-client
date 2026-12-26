package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/*
 * Why: the passages come again with every write to the books, and each start asks the server for the free studies left,
 * so the card only starts over when the day's own passages change.
 */
internal fun Flow<List<PassageModel>?>.toDayStudyStarts(
    route: DayNavRoute,
    getLabel: (List<PassageModel>) -> String,
): Flow<DayStudyUiEvent.OnStart> = filterNotNull()
    .distinctUntilChanged()
    .map { passages ->
        DayStudyUiEvent.OnStart(
            passages = passages,
            dayRoute = route,
            label = getLabel(passages),
        )
    }
