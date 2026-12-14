# episode_download_completed

**Tier:** P1 | **Domain:** Episodes

Captures an episode finishing its download, so it plays offline. With [episode_download_started](episode_download_started.md) it gives the completion rate of downloads.

## When it fires

Every file of the episode in that language (audio, timeline, subtitles, thumbnail and scene pictures) is on the device and the download is saved. It runs on the application's scope, so it fires even when the series screen was left. A download the app stopped in the middle (closed, killed, suspended by iOS, or offline) and resumed on its own fires it once when it ends, with no second [episode_download_started](episode_download_started.md).

## Trigger source

`core/episodes/src/commonMain/kotlin/com/quare/bibleplanner/core/episodes/domain/coordinator/EpisodeDownloadCoordinatorImpl.kt` — `report`, after `EpisodeDownloadRepository.download` succeeds

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode downloaded |
| `language` | string | `pt-BR` | The language downloaded |
| `size_mb` | int | `14` | What the download takes on the device, in whole megabytes |

## Notes

- Not tied to a `UiEvent`: the download finishes with no screen involved.
