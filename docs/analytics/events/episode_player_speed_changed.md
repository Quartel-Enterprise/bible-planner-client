# episode_player_speed_changed

**Tier:** P2 | **Domain:** Episodes

The playback speed was changed from the episode player's speed panel, or with its keys.

## When it fires

Tap on a suggested speed, on − or +, or the release of the speed slider (once per drag, not per step it passes). The `<` and `>` keys, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, change it by the same step as − and +, and so do their entries in the Mac's and the iPad's Episode menu.

On the watch, a tap on Speed, which goes to the next suggested speed.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSpeedChange`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnSpeedClick` (`source = "preset"`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `speed` | double | `1.35` | The new speed: a multiple of `0.05` from `0.25` to `2` |
| `source` | string | `preset` | `preset` (a suggested speed) \| `step` (− or +, and the `<` and `>` keys) \| `slider` |

## Notes

- The speed is shared with chapter listening and saved on the device.
- The panel stays open after a change, so trying a few speeds sends one event each.
