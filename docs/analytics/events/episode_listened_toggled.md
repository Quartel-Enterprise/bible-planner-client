# episode_listened_toggled

**Tier:** P2 | **Domain:** Episodes

Captures the person marking an episode as completed, or as not completed, by hand instead of hearing it to the end.

## When it fires

- On the series screen, an episode row's "Mark as completed" or "Mark as not completed" action is chosen (long-press on
  Android, the context menu on iOS and macOS, the row menu on the web).
- In the player, "Mark as completed" on the episode on screen, or on a row of the series below it.
- On the watch, "Mark as completed" or "Mark as not completed" under the player.

## Trigger source

- `core/chapter_listening/src/commonMain/kotlin/com/quare/bibleplanner/core/chapterlistening/domain/episode/EpisodeListenedActions.kt` — reached from `EpisodeSeriesUiEvent.OnListenedToggle` and `EpisodePlayerUiEvent.OnFinishedToggle` (through `EpisodePlayerSeriesActions.kt`) and, on the watch, `WatchEpisodePlayerUiEvent.OnCompletedToggle`, `Track.Manual` (the book comes from the route)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode marked |
| `is_listened` | string | `"true"` | `"true"` marked as completed, `"false"` marked as not completed |
| `source` | string | `episode_player` | Where it was marked: `episode_series` \| `episode_player` \| `watch_episode_player` |

## Notes

- Marking the last unheard episode completes the series, which then sends [episode_series_completed](episode_series_completed.md) once the celebration is shown, as when the last episode ends. Marked from the player, the celebration waits for the series screen: the player only celebrates an episode it saw end.
- The name keeps "listened" from before the copy said "completed"; it is the same action.
- Marking as not completed clears the episode in every language and keeps where it was (in the player and in the saved progress); only an episode that has ended goes back to the start. A series celebrated before is not celebrated again.
