# episode_download_started

**Tier:** P1 | **Domain:** Episodes

Captures a Pro user starting to download an episode to listen to it offline. Demand per book and episode shows which series people keep on the device.

## When it fires

The download button of an episode's row is tapped on the series screen, or Download on the player (the episode on screen or a row of the series below it), by a Pro user. A user without Pro gets [episode_locked](episode_locked.md) with `source = "download"` instead, and the paywall opens.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeDownloadActions.kt` — `download`, reached from `EpisodeSeriesUiEvent.OnDownloadClick` and `EpisodePlayerUiEvent.OnDownloadClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode downloaded |
| `language` | string | `pt-BR` | The language downloaded: the one the row is shown in, the app's language when the episode has it, English otherwise |

## Notes

- Outcomes: [episode_download_completed](episode_download_completed.md), [episode_download_failed](episode_download_failed.md), or a cancel ([episode_download_cancelled](episode_download_cancelled.md)).
- The resume button of a paused download's Live Activity on iOS goes on with a download already counted, so it sends no second event.
- The web keeps no downloads, so it never sends this event.
