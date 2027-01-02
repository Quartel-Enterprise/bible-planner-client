package com.quare.bibleplanner.windows.bridge.screen.profile

import kotlinx.serialization.Serializable

// Why: the rows this app has a screen for. The others join as theirs do.
@Serializable
internal enum class ProfileItem {
    BecomePro,
    Donate,
    Annotations,
    Theme,
    Language,
    BibleVersion,
    StartDate,
    StudySuggestion,
    ReadingReminder,
    DeleteProgress,
    DeleteAccount,
    Instagram,
    Watch,
    MobileApp,
    Support,
    RateApp,
    ReleaseNotes,
    CheckForUpdate,
    Privacy,
    Terms,
    Connection,
}
