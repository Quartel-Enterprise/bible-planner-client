# episode_player_audio_only_toggled

**Tier:** P2 | **Domain:** Episodes

"Audio only" (Só áudio) was turned on or off in the player's settings: the episode plays without its video stage.

## When it fires

Tap on Audio only in the player's settings (the gear). Until the watch page ships, the old Video | Podcast toggle sends it (Podcast turns it on).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnAudioOnlyToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the episode plays audio only after the tap |

## Notes

- Off by default; the choice lasts until it is turned off or the app closes, and isn't saved on the device.
- Replaces `episode_player_mode_changed` (Video | Podcast), which never reached production.
