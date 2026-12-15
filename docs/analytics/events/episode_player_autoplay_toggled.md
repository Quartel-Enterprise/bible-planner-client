# episode_player_autoplay_toggled

**Tier:** P2 | **Domain:** Episodes

"Play the next one by itself" (Tocar o próximo sozinho) was turned on or off in the player's settings.

## When it fires

Tap on Play the next one by itself in the player's settings (the gear).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnAutoPlayNextToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"false"` | Whether the next episode plays by itself after the tap |

## Notes

- On by default; the choice lasts while the player is open. Off, an episode that ends shows the next one without the countdown, so [episode_player_countdown_cancelled](episode_player_countdown_cancelled.md) can't follow.
