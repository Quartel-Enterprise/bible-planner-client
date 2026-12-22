# verse_note_drawing_too_large

**Tier:** P2 | **Domain:** Verse annotations

A drawing was over the 1 MB a note takes, so it was not saved. Anything but a handful a month means the limit or the format needs work.

## When it fires

The user saves a note, or the reader's margin saves by itself, and the encoded drawing is over the limit.

## Trigger source

`feature/verse/add_note/.../presentation/VerseNoteViewModel.kt` — `VerseNoteUiEvent.OnSaveClick`; `feature/verse/add_note/.../presentation/NoteMarginViewModel.kt` — `NoteMarginUiEvent.OnDrawingChange`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- The editor stays open with the drawing on the canvas, so [verse_note_saved](verse_note_saved.md) does not fire.
