# cover_animations_toggled

**Tier:** P2 | **Domain:** Settings

Captures the user turning the animations of the book covers on or off. Shows how many people prefer still covers.

## When it fires

User flips the "Cover animations" switch in the theme-selection sheet.

## Trigger source

`feature/preferences/theme_selection/src/commonMain/kotlin/com/quare/bibleplanner/feature/themeselection/presentation/ThemeSelectionViewModel.kt` — `ThemeSelectionUiEvent.CoverAnimationsToggleClicked(isNewValueOn)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"false"` | New state of the switch |

## Notes

- The switch is only there while the covers are on (`book_covers_enabled` in Remote Config).
- The choice is kept on the device: the theme sync ([setting_sync_toggled](setting_sync_toggled.md)) doesn't carry it.
- The system's own request for less motion stops the covers too, and doesn't fire this event.
