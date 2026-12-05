package com.quare.bibleplanner.core.profile.domain.model

// Why: a name saved as spaces only is no name to show, so every screen falls back to its placeholder for it.
val UserProfile.displayNameOrNull: String?
    get() = displayName?.takeIf(String::isNotBlank)
