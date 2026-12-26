package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute

// Why: the routes the Windows app draws. Each one crosses by its name.
internal enum class RouteKind {
    Main,
    Day,
    BookDetails,
    DeleteNotes,
    EditPlanStartDate,
    DeleteAllProgress,
    AddNotesFreeWarning,
}

internal fun NavKey.toRouteKindOrNull(): RouteKind? = when (this) {
    is MainNavRoute -> RouteKind.Main
    is DayNavRoute -> RouteKind.Day
    is BookDetailsNavRoute -> RouteKind.BookDetails
    is DeleteNotesRoute -> RouteKind.DeleteNotes
    is EditPlanStartDateNavRoute -> RouteKind.EditPlanStartDate
    is DeleteAllProgressNavRoute -> RouteKind.DeleteAllProgress
    is AddNotesFreeWarningNavRoute -> RouteKind.AddNotesFreeWarning
    else -> null
}
