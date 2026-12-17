# episodes_filter_menu_dismissed

**Tier:** P2 | **Domain:** Episodes

Captures the person closing the filter menu beside the Episodes tab's search. Mirrors [books_filter_menu_dismissed](books_filter_menu_dismissed.md).

## When it fires

The person closes the Episodes filter menu without picking (tap outside, back, Escape).

## Trigger source

`feature/episodes/.../EpisodesViewModel.kt` — `EpisodesUiEvent.OnDismissFilterMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Related: [episodes_filter_menu_opened](episodes_filter_menu_opened.md).
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
