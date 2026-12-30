# phrase_selected

**Tier:** P1 | **Domain:** Verse annotations

A phrase inside a verse was selected, instead of the whole verse. The top of the phrase highlight funnel, and `method` says how people find the gesture.

## When it fires

The user holds a word, drags over the text with a mouse, or taps a phrase that is already highlighted.

## Trigger source

`feature/read/.../presentation/selection/ReadSelectionHandler.kt` — `ReadPhraseUiEvent.OnVerseTextHold`, `OnPhraseDrag`, `OnVerseTextClick`, and `OnVerseTextPick` on Windows

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `method` | string | `hold` | `hold`, `drag` or `highlight` (tapped a highlighted phrase) |
| `verse_count` | integer | 1 | How many verses the phrase runs through |

## Notes

- A drag counts once, when it opens the phrase; adjusting the phrase by its handles is not reported.
- A tap on another word is [phrase_extended](phrase_extended.md).
