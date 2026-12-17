# episodes_sort_menu_opened

**Tier:** P2 | **Domain:** Episodes

Captures the person opening the sort menu beside the Episodes tab's search. Mirrors [books_sort_menu_opened](books_sort_menu_opened.md).

## When it fires

The person taps the sort button beside the Episodes search, opening its menu.

## Trigger source

`feature/episodes/.../EpisodesViewModel.kt` — `EpisodesUiEvent.OnToggleSortMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Related: [episodes_sort_menu_dismissed](episodes_sort_menu_dismissed.md).
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
