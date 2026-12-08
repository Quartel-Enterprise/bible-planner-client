package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.Serializable

// Why: a point in the script, never in seconds, so the same visuals fit the audio of every language.
@Serializable(with = AnchorDtoSerializer::class)
internal sealed interface AnchorDto
