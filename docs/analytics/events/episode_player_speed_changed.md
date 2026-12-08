# episode_player_speed_changed

**Tier:** P2 | **Domain:** Episodes

The playback speed was changed from the episode player.

## When it fires

Tap on a speed chip of the speed sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSpeedClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `speed` | double | `1.25` | `0.75` \| `1` \| `1.25` \| `1.5` \| `1.75` \| `2` |

## Notes

- The speed is shared with chapter listening and saved on the device.
