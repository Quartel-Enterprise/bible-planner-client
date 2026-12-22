# highlight_custom_color_created

**Tier:** P1 | **Domain:** Verse annotations

A colour the user mixed themselves entered their palette. Together with `color` across users this says which hues the presets are missing.

## When it fires

The user taps Apply colour in the custom colour picker. The colour is added to the palette and applied to the selection in the same step.

## Trigger source

`feature/verse/selection_menu/.../presentation/VerseSelectionViewModel.kt` — `VerseSelectionUiEvent.OnCustomColorApplyClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `color` | string | `c:265:62` | The custom colour's key, `c:<hue>:<lightness>`, as the highlight stores it |
| `saturation` | int | `80` | The colour's saturation, 0 to 100; 80 is what every custom colour had before the picker could change it |
| `input` | string | `code` | How the colour was last set before applying: `sliders` (the saturation and brightness square or the hue bar), or `code` when a hex or RGB code was typed |

## Notes

- A typed code is kept as the nearest colour the palette can hold (its hue, its lightness brought into 30–85, and the saturation that keeps its chroma there), so `color` is that colour, not the typed one.
- App versions up to 2.15 only read a key shaped `c:<int>:<int>`, so a saturation other than 80 is written as leading zeros they ignore: the tens of `(saturation - 80) mod 101` before the hue and its units before the lightness (`c:00240:30` is hue 240, lightness 30, saturation 100). Read `saturation` instead of decoding the key.
- Always immediately followed by [verse_highlight_applied](verse_highlight_applied.md), or [phrase_highlight_applied](phrase_highlight_applied.md) over a phrase, with `is_custom=true`.
- The palette keeps only the four most recent mixes; an evicted colour is not reported, and highlights made with it keep rendering because the colour components live in the highlight itself.
