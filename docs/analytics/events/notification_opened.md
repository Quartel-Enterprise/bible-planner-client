# notification_opened

**Tier:** P2 | **Domain:** Settings

Captures the user tapping a local notification and being routed back into the app. Measures whether notifications actually re-engage users, justifying (or not) adding more notification types.

## When it fires

User taps a notification and the app routes the tap to a destination — the Bible-version manager after a version download completes or fails, the reader on the day's first unread chapter from the daily reading reminder (the notification itself or its "Read now" button), the episode's series from an episode download's Live Activity on iOS or its notification on Windows, or just the app after a watch is connected.

## Trigger source

Platform tap-routing glue, not a ViewModel:

- The reading reminder: `core/reading_reminder/src/commonMain/kotlin/com/quare/bibleplanner/core/readingreminder/domain/usecase/impl/OpenReminderDayUseCase.kt`, called on Android by `MainActivity.handleReadingReminder` and on iOS and macOS by `shared/src/appleMain/kotlin/com/quare/bibleplanner/notification/ReadingReminderResponses.kt`, and on Windows by its bridge's `HandleRemindersEvent`
- Android: `shared/src/androidMain/kotlin/com/quare/bibleplanner/MainActivity.kt` — `handleNotificationIntent` (checks the `EXTRA_NAVIGATE_TO_BIBLE_VERSIONS` extra, sends `BibleVersionSelectorRoute` on the `Navigator`; `WatchConnectedNotice.EXTRA_IS_WATCH_CONNECTED` only opens the app)
- Windows, a download that ended: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/downloads/HandleDownloadsEvent.kt`
- iOS, an episode download's Live Activity: `iosApp/iosApp/iOSApp.swift` — `onOpenURL` → `DownloadActions.openEpisode()` (`shared/src/iosMain/kotlin/com/quare/bibleplanner/DownloadActions.kt`)
- iOS and macOS: `iosApp/iosApp/NotificationDelegate.swift` (shared by the iOS and macOS apps) — `didReceive` → `NotificationTapRouter.routeToBibleVersions()` (`shared/src/appleMain/kotlin/com/quare/bibleplanner/notification/NotificationTapRouter.kt`). On iOS the watch notice goes to `shared/src/iosMain/kotlin/com/quare/bibleplanner/watch/WatchConnectedResponses.kt`, which only logs it

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `type` | string | `version_download_complete` | Notification type: `reading_reminder`, `version_download_complete`, or `version_download_error` for a failed download's notification on iOS, macOS and Windows (Android logs every download tap as `version_download_complete`), `episode_download` for an episode download's Live Activity on iOS or its notification on Windows, whatever its state, or `watch_connected` on Android and iOS |

## Notes

- On Android the download's type comes from a boolean intent extra, so each of its taps is `version_download_complete`. On iOS and macOS `NotificationTapRouter` reads it from the tapped notification's identifier (`<versionId>_error` is `version_download_error`); a Live Activity tap, which has none, is `version_download_complete`.
- Handles both cold start (`onCreate`) and warm resume (`onNewIntent`) on Android.
- Related: [notification_permission_result](notification_permission_result.md), [bible_version_download_completed](bible_version_download_completed.md).
