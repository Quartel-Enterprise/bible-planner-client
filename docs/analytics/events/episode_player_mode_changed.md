# episode_player_mode_changed

**Tier:** P2 | **Domain:** Episodes

The player switched between the video stage and the podcast transcript.

## When it fires

Tap on the Video | Podcast toggle.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnModeClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `mode` | string | `podcast` | The mode chosen: `video` \| `podcast` |
