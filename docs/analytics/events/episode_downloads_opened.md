# episode_downloads_opened

**Tier:** P2 | **Domain:** Episodes

Captures the person opening the list of downloaded episodes, where each one's size shows and can be removed.

## When it fires

The downloads button in the series screen's top bar is tapped. The list is a sheet of the series screen, not a route, so no `screen_view` follows.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/model/EpisodeSeriesUiEvent.kt` — `OnManageDownloadsClick`, `Track.Automatic`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `episode_series` | Where the list was opened from; only the series screen today |
