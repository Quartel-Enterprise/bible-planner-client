# bible_version_filter_menu_dismissed

**Tier:** P2 | **Domain:** BibleVersions

Captures the person closing the Bible versions screen's filter menu without picking an option. Mirrors
[episodes_filter_menu_dismissed](episodes_filter_menu_dismissed.md).

## When it fires

The person taps outside the open filter menu, or presses Escape or the system back.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnDismissFilterMenu`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Picking an option closes the menu too, which is [bible_version_filter_toggled](bible_version_filter_toggled.md) instead.
- The iOS and macOS apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it.
