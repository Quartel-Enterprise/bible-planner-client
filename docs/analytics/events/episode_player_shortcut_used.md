# episode_player_shortcut_used

**Tier:** P2 | **Domain:** Episodes

A keyboard shortcut of the episode player was used, for the first time in that player.

## When it fires

The first time each shortcut is pressed while an episode player is open: with a keyboard, or through its entry in the Mac's or the iPad's menu bar. Later presses of the same shortcut in the same player don't send it again.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlayerShortcutActions.kt` — `EpisodePlayerUiEvent` `OnShortcutPress` and `OnShortcutPercentPress` (manual: it depends on the shortcuts already used)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `shortcut` | string | `skip_forward_short` | `play_pause` \| `skip_backward_short` \| `skip_forward_short` (5 s) \| `skip_backward` \| `skip_forward` (10 s) \| `seek_to_start` \| `seek_to_end` \| `seek_to_percent` \| `slower` \| `faster` \| `previous_episode` \| `next_episode` \| `full_screen` \| `theater_mode` \| `minimize` \| `subtitles` \| `transcript` \| `mute` \| `volume_up` \| `volume_down` \| `shortcuts_list` |

## Notes

- It tells who uses the keyboard and for what. How often a key is used is not in it: a shortcut also sends the event of the button it stands for (`episode_player_control_clicked`, `episode_player_speed_changed`, and so on), on every press but the repeats of a held key.
- In full screen on Android and Apple, `R` with the transcript already open behind the closed panel only shows the panel, and isn't counted.
- `mute`, `volume_up` and `volume_down` only come from the web: elsewhere the volume belongs to the device.
