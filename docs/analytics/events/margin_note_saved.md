# margin_note_saved

**Tier:** P1 | **Domain:** Verse annotations

Something written by hand in the reader's margin was saved. The completion signal of the margin, which has no save button.

## When it fires

About a second after the pen rests on a verse's margin, or when the reader leaves the chapter before that. Once per pause, not per stroke.

## Trigger source

`feature/verse/add_note/.../presentation/NoteMarginViewModel.kt` — `NoteMarginUiEvent.OnDrawingChange`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_existing` | string | `"false"` | Whether the verse already had a note |
| `has_drawing` | string | `"true"` | Whether the note has something written by hand |

## Notes

- `has_drawing=false` means everything drawn there was erased; a note without text is then deleted.
- A new note a free user has no room for logs [verse_notes_limit_reached](verse_notes_limit_reached.md) with `source=reader_margin` instead.
