# setting_sync_toggled

**Tier:** P2 | **Domain:** Settings

Captures the user turning cross-device sync on or off for a preference group. Measures adoption of the synced-preferences feature, which is only available to logged-in users and therefore also acts as a soft login incentive.

## When it fires

User flips the "sync" switch in the theme-selection sheet (theme group), in the app-language sheet (language), in the study-suggestion sheet (study_suggestion) or in the Bible versions, the watch's included (bible_version).

## Trigger source

Five trigger points:

- `feature/preferences/theme_selection/src/commonMain/kotlin/com/quare/bibleplanner/feature/themeselection/presentation/ThemeSelectionViewModel.kt` — `ThemeSelectionUiEvent.SyncToggleClicked(isNewValueOn)`
- `feature/preferences/app_language/src/commonMain/kotlin/com/quare/bibleplanner/feature/applanguage/presentation/AppLanguageViewModel.kt` — `AppLanguageUiEvent.SyncToggleClicked(isNewValueOn)`
- `feature/preferences/study_suggestion/src/commonMain/kotlin/com/quare/bibleplanner/feature/studysuggestion/presentation/viewmodel/StudySuggestionViewModel.kt` — `StudySuggestionUiEvent.SyncToggleClicked(isNewValueOn)`
- `feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.SyncToggleClicked(isNewValueOn)`
- `core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/presentation/version/WatchBibleVersionPresenter.kt` — `WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn)` (`source=watch_bible_version`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `setting` | string | `theme` | Which preference group the toggle controls: `theme` \| `language` \| `study_suggestion` \| `bible_version` |
| `is_enabled` | string | `"true"` | New state of the sync switch |
| `source` | string | `watch_bible_version` | Only on the watch |

## Notes

- The plan draft listed a `dynamic_colors` value, but the code has no independent sync toggle for dynamic colors: the theme sync switch (`THEME_SYNC_ENABLED`) mirrors theme, contrast and dynamic colors together (`SetThemeSyncEnabledUseCase`). Only `theme`, `language`, `study_suggestion` and `bible_version` are valid values.
- The `study_suggestion` switch (`STUDY_SUGGESTION_SYNC_ENABLED`) mirrors the suggestion's enabled flag and presentation mode together.
- The `bible_version` switch (`BIBLE_VERSION_SYNC_ENABLED`) is the only one that is on until the user turns it off.
- When the user is logged out the switch is blocked and emits `SyncToggleBlockedClicked` instead, which routes to the login warning — captured by `login_warning_shown` with `reason` `preferences_theme`/`preferences_language`/`preferences_study_suggestion`/`preferences_bible_version`, not by this event.
- Related: [theme_changed](theme_changed.md), [language_changed](language_changed.md).
