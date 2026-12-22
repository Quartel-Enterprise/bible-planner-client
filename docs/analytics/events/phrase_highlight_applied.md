# phrase_highlight_applied

**Tier:** P1 | **Domain:** Verse annotations

A phrase was marked with a colour. The headline signal of phrase highlights, next to [verse_highlight_applied](verse_highlight_applied.md) for whole verses.

## When it fires

The user taps a palette colour the whole phrase does not already carry, or highlights a phrase with a stylus stroke.

## Trigger source

`feature/verse/selection_menu/.../presentation/VerseSelectionViewModel.kt` — `VerseSelectionUiEvent.OnHighlightColorClick`; `feature/read/.../presentation/selection/ReadPhraseHighlighter.kt` — `ReadPhraseUiEvent.OnStylusStroke`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `color` | string | `yellow` | The colour key, as in [verse_highlight_applied](verse_highlight_applied.md) |
| `is_custom` | string | `"false"` | Whether the colour was one the user mixed rather than a preset |
| `verse_count` | integer | 1 | How many verses the phrase runs through |
| `source` | string | `panel` | `panel` or `stylus` |

## Notes

- A stroke over words that already have the colour changes nothing and is not reported.
- A stroke taken back is also [phrase_highlight_undone](phrase_highlight_undone.md).
