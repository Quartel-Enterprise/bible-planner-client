# verse_note_clear_opened

**Tier:** P2 | **Domain:** Verse annotations

The confirmation to clear what was written by hand in a note was opened.

## When it fires

The user taps Clear on the handwriting page and there is something to clear.

## Trigger source

`feature/verse/add_note/.../presentation/VerseNoteViewModel.kt` — `VerseNoteUiEvent.OnClearDrawingClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- On an empty canvas the tap does nothing and logs nothing.
- Ends in [verse_note_clear_confirmed](verse_note_clear_confirmed.md) or [verse_note_clear_cancelled](verse_note_clear_cancelled.md).
