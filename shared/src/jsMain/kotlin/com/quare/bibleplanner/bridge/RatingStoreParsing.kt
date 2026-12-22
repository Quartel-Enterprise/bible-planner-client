package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore

// Why: a store crosses from React as its RatingStore name ("PLAY_STORE", "APP_STORE"); one the app doesn't have is null.
internal fun ratingStoreOrNull(name: String): RatingStore? = RatingStore.entries.find { it.name == name }
