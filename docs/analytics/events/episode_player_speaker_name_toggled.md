# episode_player_speaker_name_toggled

**Tier:** P2 | **Domain:** Episodes

The speaker's name before each subtitle was turned on or off.

## When it fires

Tap on Show who is speaking in the subtitles sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSpeakerNameToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the name shows after the tap |

## Notes

- Off by default; the choice lasts while the player is open.
