# episode_downloads_deleted_all

**Tier:** P2 | **Domain:** Episodes

Captures the person removing every downloaded episode at once, from the downloads list.

## When it fires

"Remove all" is tapped in the downloads list and confirmed. Downloads under way are stopped too, each sending [episode_download_cancelled](episode_download_cancelled.md) first.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeDownloadActions.kt` — `deleteAll`, reached from `EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `count` | int | `5` | How many episodes were removed: the downloaded ones plus the downloads under way it cancelled |
