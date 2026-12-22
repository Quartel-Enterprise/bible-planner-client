# phrase_highlight_undone

**Tier:** P1 | **Domain:** Verse annotations

A stylus highlight was taken back. Against [phrase_highlight_applied](phrase_highlight_applied.md) with `source=stylus`, it says how often a stroke is a mistake.

## When it fires

The user taps Undo in the message shown after a stylus stroke.

## Trigger source

`feature/read/.../presentation/selection/ReadPhraseHighlighter.kt` — `ReadPhraseUiEvent.OnPhraseHighlightUndoClick`

## Parameters

None.

## Notes

- The message leaves by itself after a few seconds, or when a selection opens; that is not reported.
- A tap that takes nothing back, because a newer stroke was already being written, is not reported.
