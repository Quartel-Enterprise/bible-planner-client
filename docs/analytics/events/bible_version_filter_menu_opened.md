# bible_version_filter_menu_opened

**Tier:** P2 | **Domain:** BibleVersions

Captures the person opening the filter menu beside the Bible versions screen's search. Mirrors
[episodes_filter_menu_opened](episodes_filter_menu_opened.md).

## When it fires

The person taps the filter button beside the "Search versions" field, opening its menu.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnToggleFilterMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Related: [bible_version_filter_menu_dismissed](bible_version_filter_menu_dismissed.md).
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
