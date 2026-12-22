# episode_player_mute_toggled

**Tier:** P2 | **Domain:** Episodes

The sound of the episode player was turned off or on.

## When it fires

On the web, a click on the "Mute" or "Unmute" button of the video's bar, or the `M` key.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnMuteToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_muted` | string | `"true"` | Whether the episode is muted after the click |

## Notes

- "Unmute" in the mini player is [episode_mini_player_control_clicked](episode_mini_player_control_clicked.md).
- The choice is kept on the device. Dragging the volume to 0 sends [episode_player_volume_changed](episode_player_volume_changed.md) instead.
