# episode_player_shortcut_changed

**Tier:** P2 | **Domain:** Episodes

A key of the episode player was changed.

## When it fires

The new key was pressed in the "Keyboard shortcuts" list of the episode player and was free, or "Replace" (or Enter) took it from the shortcut that had it.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlayerShortcutEditor.kt` — `OnNewKeyPress` and `OnReplaceClick` (manual: whether the key is free depends on the saved keys)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `shortcut` | string | `full_screen` | The shortcut whose key was being changed, by the names of [episode_player_shortcut_used](episode_player_shortcut_used.md) |
| `is_replacement` | string | `"false"` | Whether the key was taken from another shortcut, which is left without it |

## Notes

- The key itself is not sent.
- The keys are kept on the device, not synced.
