package com.quare.bibleplanner.feature.main.presentation.navhost

import com.quare.bibleplanner.core.model.route.MainNavRouteDestination

// Why: a name that stays the same across releases and obfuscation, so the saved selected tab restores the same tab.
internal fun MainNavRouteDestination.toSavedKey(): String = when (this) {
    MainNavRouteDestination.Plans -> "plans"
    MainNavRouteDestination.Books -> "books"
    MainNavRouteDestination.Episodes -> "episodes"
    MainNavRouteDestination.Profile -> "profile"
}
