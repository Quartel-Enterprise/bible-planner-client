# reader_appearance_opened

**Tier:** P2 | **Domain:** Reader

The reading appearance sheet was opened — the entry point to text size, typeface and the focus aids.

## When it fires

The user taps the Aa button in the reader or, on a phone held upright, where the bar has no such button, chooses Reading appearance in the "More options" menu.

## Trigger source

`feature/read/.../presentation/ReadViewModel.kt` — `ReadUiEvent.OnAppearanceClick` (the button)

`feature/read/.../presentation/shortcuts/ReadShortcutsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect` (the menu)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `more_options` | `read_screen` (the button) or `more_options` (the reader's menu). Absent in app versions from before the menu had the entry, where only the button sent the event |

## Notes

- `source=more_options` is preceded by [reader_more_option_selected](reader_more_option_selected.md) with `option=appearance`.
- The sheet's impression is covered by [screen_view](screen_view.md) (`screen_name=reader_appearance`); this measures click-through rate.
