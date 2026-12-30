# bible_version_manage_clicked

**Tier:** P2 | **Domain:** BibleVersions

Captures the user opening Bible version management from the Read screen or, on the watch, from the reader or the day. Shows how often the version selector is reached from within an active reading session, as opposed to from Settings.

## When it fires

The user taps the Bible version chip on the Read screen, or chooses Manage Bible Versions in the reader's "More options" menu, opening the Bible version selector. On the watches, Wear OS and Apple's, the user taps the version in the reader's header (or under "No connection"), or Bible version in the day's list.

## Trigger source

`feature/read/.../presentation/model/ReadUiEvent.kt` — `ReadUiEvent.ManageBibleVersions`

`feature/read/.../presentation/shortcuts/ReadShortcutsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect`

`core/watch/.../presentation/reader/WatchReaderUiEvent.kt` — `WatchReaderUiEvent.OnVersionClick` (`source=watch_reader`)

`core/watch/.../presentation/day/WatchDayUiEvent.kt` — `WatchDayUiEvent.OnVersionClick` (`source=watch_day`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `read_screen` | Surface the manage action was triggered from: `read_screen` (the version chip, or the Manage Bible Versions button of the chapter-not-found error), `more_options` (the reader's menu), `watch_reader` or `watch_day` |

## Notes

- The resulting selector screen's own impression is covered by `screen_view` (`screen_name=bible_version_selector`, `watch_bible_version` on the watch); this event captures the entry point instead.
