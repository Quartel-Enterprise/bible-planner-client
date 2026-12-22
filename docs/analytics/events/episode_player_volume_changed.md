# episode_player_volume_changed

**Tier:** P2 | **Domain:** Episodes

The volume of the episode player was changed with its slider or its keys.

## When it fires

On the web, once the volume slider of the video's bar is let go, or on each step of its arrow keys. The Up and Down arrows, after a click on the video or in full screen, send it when the key is let go. Never while it is being dragged. A phone's layout and the browsers that leave the volume to the device (Safari on the iPad) have no slider.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnVolumeChange`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `percent` | int | `60` | The volume chosen, from 0 to 100 |

## Notes

- The volume is kept on the device and only applies to episodes. The other platforms use the system's volume and never send it.
