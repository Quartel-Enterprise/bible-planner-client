# episode_player_speed_changed

**Tier:** P2 | **Domain:** Episodes

The playback speed was changed from the episode player's speed panel.

## When it fires

Tap on a suggested speed, on − or +, or the release of the speed slider (once per drag, not per step it passes).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSpeedChange`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `speed` | double | `1.35` | The new speed: a multiple of `0.05` from `0.25` to `2` |
| `source` | string | `preset` | `preset` (a suggested speed) \| `step` (− or +) \| `slider` |

## Notes

- The speed is shared with chapter listening and saved on the device.
- The panel stays open after a change, so trying a few speeds sends one event each.
