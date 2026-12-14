# episode_series_completed

**Tier:** P1 | **Domain:** Episodes

Captures the series achievement: a person who heard every published episode of a book's series to the end. It is the completion signal of the series as a whole, beside the per-episode progress.

## When it fires

A series counts as completed once every published episode of its book was heard to the end (in any language), with more episodes than were last celebrated; that count stays pending until a screen shows the congratulations dialog, so it survives leaving the screen. Two screens draw it, from the same synced count, so whichever shows it first uses it up for the other:

- **The player** (`EpisodePlayerUiState.Loaded.pendingCelebrationEpisodeCount`), once the episode on screen ended and completed the series. The next episode's countdown waits until the person closes the dialog, and the player reports it then (`EpisodePlayerUiEvent.OnSeriesCompletedShown`) on every platform.
- **The series screen** (`EpisodeSeriesUiState.Loaded.pendingCelebrationEpisodeCount`), for a series completed with no player on screen (the episode ended from the mini player or the lock screen). It holds the count back while any player screen shows, so the two never both draw it. It reports `EpisodeSeriesUiEvent.OnSeriesCompletedShown` as the dialog appears on Android, and once it is closed on iOS, macOS and the web.

The event fires on that report; only then is the count saved in the synced preferences (`episode_series_celebrated_<book>`), so another device doesn't celebrate again, and episodes published later earn a new one.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/SeriesCompletionCelebrator.kt` — `markShown`, reached from `EpisodeSeriesUiEvent.OnSeriesCompletedShown` (`Track.Manual`) in `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt`, and from `EpisodePlayerUiEvent.OnSeriesCompletedShown` (`Track.Manual`) in `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` through `helper/EpisodePlayerCelebration.kt`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_count` | int | `16` | How many published episodes were heard |
| `source` | string | `episode_player` | The screen that showed it: `episode_player` or `episode_series` |

## Notes

- The `UiEvent` is the screen's report, not a tap.
