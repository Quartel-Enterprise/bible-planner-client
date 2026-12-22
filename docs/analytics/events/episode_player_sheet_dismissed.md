# episode_player_sheet_dismissed

**Tier:** P2 | **Domain:** Episodes

A settings sheet of the episode player was closed without picking an option.

## When it fires

Close button, swipe down, tap outside or system back on an open sheet. On the web's wider layouts, whose settings are a
panel over the video with no close button: Escape, a click outside or a second click on the gear. Picking a language, speed or timer closes it without this event.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSheetDismiss` (manual: the sheet comes from the state)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `type` | string | `speed` | `settings` \| `audio_language` \| `speed` \| `sleep_timer` \| `shortcuts` |
