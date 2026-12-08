# episode_playback_toggled

**Tier:** P2 | **Domain:** Episodes

Captures the user pausing or resuming the episode already in the player by tapping it again.

## When it fires

User taps the row, or the continue button, of the episode loaded in the player while it is loading, playing, paused or interrupted. An episode heard to the end or that failed to load starts over instead and is not logged here.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlaybackStarter.kt` — `start`, reached from `EpisodeSeriesUiEvent.OnEpisodeClick` and the three `OnContinueClick` events

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode toggled |
| `is_playing` | string | `"false"` | Whether the episode plays after the tap (`"false"` when it paused it) |
