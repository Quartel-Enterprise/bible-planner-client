package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute

// Why: the routes the Windows app draws. Each one crosses by its name.
internal enum class RouteKind {
    Main,
    Day,
    BookDetails,
    Reader,
    BibleVersions,
    ReaderAppearance,
    DeleteVersion,
    PendingBibleUpdates,
    DeleteNotes,
    EditPlanStartDate,
    DeleteAllProgress,
    AddNotesFreeWarning,
}

internal fun NavKey.toRouteKindOrNull(): RouteKind? = when (this) {
    is MainNavRoute -> RouteKind.Main
    is DayNavRoute -> RouteKind.Day
    is BookDetailsNavRoute -> RouteKind.BookDetails
    is ReadNavRoute -> RouteKind.Reader
    is BibleVersionSelectorRoute -> RouteKind.BibleVersions
    is ReaderAppearanceNavRoute -> RouteKind.ReaderAppearance
    is DeleteVersionNavRoute -> RouteKind.DeleteVersion
    is PendingBibleUpdatesNavRoute -> RouteKind.PendingBibleUpdates
    is DeleteNotesRoute -> RouteKind.DeleteNotes
    is EditPlanStartDateNavRoute -> RouteKind.EditPlanStartDate
    is DeleteAllProgressNavRoute -> RouteKind.DeleteAllProgress
    is AddNotesFreeWarningNavRoute -> RouteKind.AddNotesFreeWarning
    else -> null
}
