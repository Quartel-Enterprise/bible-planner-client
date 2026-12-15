# episode_download_cancelled

**Tier:** P2 | **Domain:** Episodes

Captures the person stopping a download under way.

## When it fires

The progress button of a downloading episode's row is tapped on the series screen, or on the player (the episode on screen or a row of the series below it), or "Remove all" in the downloads list is confirmed while it downloads (once for each download it stops). The files written so far are removed.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeDownloadActions.kt` — `cancel`, reached from `EpisodeSeriesUiEvent.OnCancelDownloadClick` and `EpisodePlayerUiEvent.OnCancelDownloadClick`, and `deleteAll`, reached from `EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode |
| `language` | string | `pt-BR` | The language being downloaded |
