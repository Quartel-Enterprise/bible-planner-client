# episode_listened_toggled

**Tier:** P2 | **Domain:** Episodes

Captures the person marking an episode as listened, or as not listened, by hand instead of hearing it to the end.

## When it fires

- On the series screen, an episode row's "Mark as listened" or "Mark as not listened" action is chosen (long-press on
  Android, the context menu on iOS and macOS, the row menu on the web).

## Trigger source

- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeListenedActions.kt` — reached from `EpisodeSeriesUiEvent.OnListenedToggle`, `Track.Manual` (the book comes from the route)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode marked |
| `is_listened` | string | `"true"` | `"true"` marked as listened, `"false"` marked as not listened |

## Notes

- Marking the last unheard episode completes the series, which then sends [episode_series_completed](episode_series_completed.md) once the celebration is shown, as when the last episode ends.
- Marking as not listened clears the episode in every language and sends it back to the start; a series celebrated before is not celebrated again.
