# episode_player_sheet_opened

**Tier:** P2 | **Domain:** Episodes

A settings sheet of the episode player was opened.

## When it fires

Tap on the gear (`settings`), or on Speed, the audio language or Sleep timer inside the gear's Player settings sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSheetOpen`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `type` | string | `audio_language` | `settings` \| `audio_language` \| `speed` \| `sleep_timer` |
