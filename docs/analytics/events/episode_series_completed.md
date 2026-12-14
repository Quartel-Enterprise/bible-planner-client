# episode_series_completed

**Tier:** P1 | **Domain:** Episodes

Captures the series achievement: a person who heard every published episode of a book's series to the end. It is the completion signal of the series as a whole, beside the per-episode progress.

## When it fires

The series screen sees every published episode of its book finished (in any language), with more episodes than were last celebrated, and keeps that count in `EpisodeSeriesUiState.Loaded.pendingCelebrationEpisodeCount` until a screen shows it, so it survives leaving the series (the last episode finishing in the player). The event fires when the screen reports that it showed the congratulations dialog (`OnSeriesCompletedShown`); only then is the count saved in the synced preferences (`episode_series_celebrated_<book>`), so another device doesn't celebrate again, and episodes published later earn a new one. A platform that doesn't draw the dialog yet (iOS, macOS and the web today) never sends it, so the celebration stays pending for it instead of being used up.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/SeriesCompletionCelebrator.kt` — `markShown`, reached from `EpisodeSeriesUiEvent.OnSeriesCompletedShown` (`Track.Manual`) in `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_count` | int | `16` | How many published episodes were heard |

## Notes

- The `UiEvent` is the screen's report, not a tap: Android sends it as the dialog appears.
