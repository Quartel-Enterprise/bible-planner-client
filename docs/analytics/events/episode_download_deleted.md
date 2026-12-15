# episode_download_deleted

**Tier:** P2 | **Domain:** Episodes

Captures the person removing one downloaded episode from the device.

## When it fires

- On a downloaded episode's row, its button is tapped and the removal confirmed (`source = "episode_series"`).
- On the player, the episode on screen's or a row's download is removed and the removal confirmed (`source = "episode_player"`).
- In the downloads list, an episode's remove button is tapped (`source = "downloads"`).

## Trigger source

- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeDownloadActions.kt` — `delete`, reached from `EpisodeSeriesUiEvent.OnDeleteDownloadClick` and `EpisodePlayerUiEvent.OnDeleteDownloadClick`
- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/model/EpisodeSeriesUiEvent.kt` — `OnDeleteListedDownloadClick`, `Track.Automatic`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode removed |
| `language` | string | `pt-BR` | The language removed |
| `source` | string | `downloads` | `episode_series` (the row) \| `episode_player` (the player: the episode on screen or a row below it) \| `downloads` (the downloads list) |

## Notes

- Removing them all at once sends [episode_downloads_deleted_all](episode_downloads_deleted_all.md) instead.
