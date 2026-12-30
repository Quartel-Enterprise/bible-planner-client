# phrase_extended

**Tier:** P2 | **Domain:** Verse annotations

The open phrase was taken up to another word with a tap.

## When it fires

The user taps a word while a phrase is selected (on Windows, clicks it with Shift). A word inside the phrase makes it shorter, and counts too.

## Trigger source

`feature/read/.../presentation/selection/ReadSelectionHandler.kt` — `ReadPhraseUiEvent.OnVerseTextClick`, and `ReadPhraseUiEvent.OnVerseTextPick` on Windows

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `verse_count` | integer | 2 | How many verses the phrase runs through after the tap |

## Notes

- Dragging a handle does the same without an event, since it is not a click.
