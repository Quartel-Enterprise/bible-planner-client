# episode_series_continue_clicked

**Tier:** P1 | **Domain:** Episodes

Captures the user tapping the button that goes on with a series: "Continue · Ep. N", "Start · Ep. N" or "Listen again", or the "Continue listening" row of the Episodes tab.

## When it fires

User taps the continue button. The episode is the one last heard partway (by its last save), else the first one not heard to the end, else the series' first episode to hear it again.

On the watch, Listen on the Episodes page.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlaybackRequester.kt` — `requestContinuePlayback`, called for:

- `EpisodesUiEvent.OnContinueClick` (`source = "episodes_tab"`)
- `EpisodeSeriesUiEvent.OnContinueClick` (`source = "episode_series"`)
- `BookEpisodesSectionUiEvent.OnContinueClick` (`source = "book_details"`)
- `core/watch/.../presentation/episodes/WatchEpisodesPresenter.kt` — `WatchEpisodesUiEvent.OnListenClick` (`source = "watch_episodes"`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode the button plays; `0` is a book's introduction |
| `source` | string | `episode_series` | Where the button was tapped: `episodes_tab` \| `episode_series` \| `book_details` \| `watch_episodes` |

## Notes

- A locked episode logs [episode_locked](episode_locked.md) right after; the episode already in the player logs [episode_playback_toggled](episode_playback_toggled.md) instead of starting again.
