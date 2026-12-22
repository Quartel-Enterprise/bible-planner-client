# episode_player_shortcut_edit_started

**Tier:** P2 | **Domain:** Episodes

A key of the episode player was chosen to be changed.

## When it fires

Tap or click on a key, or on "No key", in the "Keyboard shortcuts" list of the episode player, on every platform.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/model/EpisodePlayerShortcutEditUiEvent.kt` — `OnKeyClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `shortcut` | string | `full_screen` | The shortcut whose key was being changed, by the names of [episode_player_shortcut_used](episode_player_shortcut_used.md) |

## Notes

- Only the shortcuts that can change: the digits, the Up and Down arrows and `?` keep their keys.
- Choosing another key while one is being changed sends it again, for the new one.
