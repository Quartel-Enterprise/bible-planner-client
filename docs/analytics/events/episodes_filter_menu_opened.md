# episodes_filter_menu_opened

**Tier:** P2 | **Domain:** Episodes

Captures the person opening the filter menu beside the Episodes tab's search. Mirrors [books_filter_menu_opened](books_filter_menu_opened.md).

## When it fires

The person taps the filter button beside the Episodes search, opening its menu.

## Trigger source

`feature/episodes/.../EpisodesViewModel.kt` — `EpisodesUiEvent.OnToggleFilterMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Related: [episodes_filter_menu_dismissed](episodes_filter_menu_dismissed.md).
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
