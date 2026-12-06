# reader_ruler_height_changed

**Tier:** P2 | **Domain:** Reader

Captures the reader resizing the reading ruler's band. The band covers one line by default; widening it says the ruler is being used to hold a whole verse or paragraph rather than a single line, which is what tells us whether the default is the right one.

## When it fires

The user drags the "Band height" slider in the reading appearance sheet (on the web, steps its minus and plus buttons, one event per step), or steps the band with the minus and plus buttons of the ruler's own bar. The native readers show that bar while the ruler is on in a wide window: floating at the bottom of the reading pane, or among the controls below the hinge of a foldable standing half open; the web shows it floating at the bottom of the reading pane from 768 pixels wide. Both only exist while the ruler is on, so every occurrence comes from someone actively reading with it.

## Trigger source

- `feature/read/.../presentation/appearance/ReaderAppearanceViewModel.kt` — `ReaderAppearanceUiEvent.OnRulerLinesChange`
- `feature/read/.../presentation/shortcuts/ReadShortcutsHandler.kt` — `ReadUiEvent.OnRulerLinesStep`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `line_count` | number | `2` | Lines of text the band now covers, 1 to 4. |
| `source` | string | `ruler` | Where it was changed: `appearance_sheet` or `ruler` (the ruler's own bar). |

## Notes

- Fires once per committed value, not continuously while the slider moves, and once per step of the ruler's bar that changes the height (a step past either end tracks nothing).
- Turning the ruler itself on or off is [reader_focus_aid_changed](reader_focus_aid_changed.md), which also covers the focused-verse aid the ruler competes with.
- Where the band sits is not tracked: it is dragged constantly while reading, and the position means nothing without the scroll offset it was dropped at.
