# phrase_highlight_removed

**Tier:** P1 | **Domain:** Verse annotations

The colour of a phrase was taken off.

## When it fires

The user taps the colour the whole phrase already carries.

## Trigger source

`feature/verse/selection_menu/.../presentation/VerseSelectionViewModel.kt` — `VerseSelectionUiEvent.OnHighlightColorClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `color` | string | `yellow` | The colour key, as in [verse_highlight_applied](verse_highlight_applied.md) |
| `is_custom` | string | `"false"` | Whether the colour was one the user mixed rather than a preset |
| `verse_count` | integer | 1 | How many verses the phrase runs through |
