# bottom_tab_clicked

**Tier:** P2 | **Domain:** Settings

Captures taps on the bottom navigation bar (Plans / Books / Episodes / Profile). Click-through on the tab bar is a distinct funnel signal from the resulting screen impression, so it is tracked separately from `screen_view`.

## When it fires

User taps a tab in the bottom navigation bar.

## Trigger source

`feature/main/src/commonMain/kotlin/com/quare/bibleplanner/feature/main/presentation/viewmodel/MainScreenViewModel.kt` — `MainScreenUiEvent.BottomNavItemClicked`. The Windows app's bridge sends the same event from `windows/bridge/.../screen/navigation/HandleNavigationEvent.kt`. The React app hands the tap to that ViewModel through `MainPresenter.handleTabClick` (`webBridge`).

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `tab` | string | `plans` | Destination tab: `plans`, `books`, `episodes` (only where episodes can play on the device), `profile` (derived from the `MainNavRouteDestination` the tap navigates to; `unknown` if an unrecognized route type is passed) |

## Notes

- The subsequent screen impression is separately captured by [screen_view](screen_view.md); this event only covers the tap itself, including taps on the already-selected tab. The web logs none while the selected tab itself is on screen, since its navigation ignores that click.
