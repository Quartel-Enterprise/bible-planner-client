package com.quare.bibleplanner.feature.episodes.presentation.helper

// Why: the web's player has its own volume and mute; everywhere else they are the device's.
internal expect val isEpisodeVolumeInPlayer: Boolean
