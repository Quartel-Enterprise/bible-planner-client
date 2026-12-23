# episode_playback_toggled

**Tier:** P2 | **Domain:** Episodes

Captures the user resuming, or pausing, the episode already in the player by tapping it again.

## When it fires

User taps the row, or the continue button, of the episode loaded in the player while it is paused or interrupted: it resumes (and, on Android, iOS and macOS, its player opens). On Android, iOS and macOS an episode playing or loading only opens its player and isn't logged; on the web, which doesn't draw the episode player yet, that tap pauses it, logged with `is_playing` `"false"`. One heard to the end or that failed to load starts over and is not logged here.

On the watch, opening the player of the episode already loaded and paused, which resumes it.

## Trigger source

`core/chapter_listening/src/commonMain/kotlin/com/quare/bibleplanner/core/chapterlistening/domain/episode/EpisodePlaybackStarter.kt` — `start`, reached from `EpisodeSeriesUiEvent.OnEpisodeClick`, the three `OnContinueClick` events and `EpisodePlayerUiEvent.OnNextEpisodeClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — when the player opens

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode resumed |
| `is_playing` | string | `"true"` | Whether the episode plays after the tap (`"false"` when it paused it, only where no player screen opens) |
