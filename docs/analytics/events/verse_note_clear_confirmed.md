# verse_note_clear_confirmed

**Tier:** P2 | **Domain:** Verse annotations

What was written by hand in a note was cleared from the canvas.

## When it fires

The user confirms the clear dialog and there is something to clear; a second tap on the button logs nothing.

## Trigger source

`feature/verse/add_note/.../presentation/VerseNoteViewModel.kt` — `VerseNoteUiEvent.OnClearDrawingConfirm`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- The note itself changes only on [verse_note_saved](verse_note_saved.md), then with `has_drawing=false`.
- Follows [verse_note_clear_opened](verse_note_clear_opened.md).
