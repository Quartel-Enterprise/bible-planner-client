# margin_note_clicked

**Tier:** P2 | **Domain:** Verse annotations

A note shown in the reader's margin was opened in the editor.

## When it fires

The user taps a note in the margin.

## Trigger source

`feature/verse/add_note/.../presentation/NoteMarginViewModel.kt` — `NoteMarginUiEvent.OnNoteClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- The other ways into the same editor are [verse_note_opened](verse_note_opened.md), [verse_note_icon_clicked](verse_note_icon_clicked.md) and [annotation_note_opened](annotation_note_opened.md).
