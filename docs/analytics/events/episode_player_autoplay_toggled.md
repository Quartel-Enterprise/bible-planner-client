# episode_player_autoplay_toggled

**Tier:** P2 | **Domain:** Episodes

Autoplay (Reprodução automática) was turned on or off with a switch of the player.

## When it fires

Tap on the autoplay switch beside the subtitles and settings buttons over the video, on Android, iOS, iPadOS, macOS and the web, or on the autoplay switch of the button row under the video where the video draws no controls of its own (Android half folded and audio-only landscape, the iPhone Duo and the iPhone landscape row).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnAutoPlayNextToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"false"` | Whether the next episode plays by itself after the tap |

## Notes

- On by default; the choice is kept on the device (not synced), so the next player starts as this one was left. Off, an episode that ends shows the next one without the countdown, so [episode_player_countdown_cancelled](episode_player_countdown_cancelled.md) can't follow.
