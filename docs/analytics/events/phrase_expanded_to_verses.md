# phrase_expanded_to_verses

**Tier:** P2 | **Domain:** Verse annotations

The selected phrase became a selection of its whole verses. Often means the user held a word by accident.

## When it fires

The user taps "Whole verse" in the selection panel.

## Trigger source

`feature/verse/selection_menu/.../presentation/VerseSelectionViewModel.kt` — `VerseSelectionUiEvent.OnWholeVersesClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `verse_count` | integer | 1 | How many verses end up selected |

## Notes

- The next colour is reported as [verse_highlight_applied](verse_highlight_applied.md).
