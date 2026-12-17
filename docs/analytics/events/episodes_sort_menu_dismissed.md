# episodes_sort_menu_dismissed

**Tier:** P2 | **Domain:** Episodes

Captures the person closing the sort menu beside the Episodes tab's search. Mirrors [books_sort_menu_dismissed](books_sort_menu_dismissed.md).

## When it fires

The person closes the Episodes sort menu without picking (tap outside, back, Escape).

## Trigger source

`feature/episodes/.../EpisodesViewModel.kt` — `EpisodesUiEvent.OnDismissSortMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- On the React web app the menu also closes after a pick, so it sends this event then too, as [books_sort_menu_dismissed](books_sort_menu_dismissed.md) does.
- Related: [episodes_sort_menu_opened](episodes_sort_menu_opened.md).
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
