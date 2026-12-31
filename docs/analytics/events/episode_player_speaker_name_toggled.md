# episode_player_speaker_name_toggled

**Tier:** P2 | **Domain:** Episodes

The speaker's name before each subtitle, and the speaker indicator in the corner of the video (bars and name), were turned on or off.

## When it fires

Tap on the Show who is speaking switch in the gear's Player settings sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSpeakerNameToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the name and the indicator show after the tap |

## Notes

- Off by default; the choice lasts until it is changed or the app closes, and isn't saved on the device.
