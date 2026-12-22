# verse_note_mode_changed

**Tier:** P2 | **Domain:** Verse annotations

The note editor was switched between typing and writing by hand. Tells how many people find the handwriting page, against how many save something drawn.

## When it fires

The user picks a side of the "Text | By hand" switch in the verse note editor. The page the editor opens on fires nothing.

## Trigger source

`feature/verse/add_note/.../presentation/VerseNoteViewModel.kt` — `VerseNoteUiEvent.OnInputModeClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `mode` | string | `handwriting` | The page picked: `text` or `handwriting` |

## Notes

- Ends in [verse_note_saved](verse_note_saved.md) with `has_drawing`.
