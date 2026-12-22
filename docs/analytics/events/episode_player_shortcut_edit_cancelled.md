# episode_player_shortcut_edit_cancelled

**Tier:** P2 | **Domain:** Episodes

The change of a key of the episode player was given up.

## When it fires

Escape, or "Cancel" under the key being changed in the "Keyboard shortcuts" list of the episode player.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/model/EpisodePlayerShortcutEditUiEvent.kt` — `OnCancelClick`

## Parameters

None.

## Notes

- Closing the list with a key still being changed doesn't send it: `episode_player_sheet_dismissed` does, with `type` `shortcuts`.
- Pressing the shortcut's own key again ends the change with no event, since nothing changed.
