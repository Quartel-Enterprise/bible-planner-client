# episode_player_shortcut_refused

**Tier:** P2 | **Domain:** Episodes

A key pressed for a shortcut of the episode player was not taken.

## When it fires

The new key was pressed in the "Keyboard shortcuts" list of the episode player and the player can't use it, or another shortcut has it; the list says which.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlayerShortcutEditor.kt` — `OnNewKeyPress` (manual: the reason depends on the saved keys)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `shortcut` | string | `full_screen` | The shortcut whose key was being changed, by the names of [episode_player_shortcut_used](episode_player_shortcut_used.md) |
| `reason` | string | `conflict` | `unsupported` (a combination, or a key with no name for the player) \| `reserved` (a digit, Up, Down or `?`) \| `conflict` (another shortcut has it) |

## Notes

- The change goes on after it, so one change can send it more than once.
- The key itself is not sent.
