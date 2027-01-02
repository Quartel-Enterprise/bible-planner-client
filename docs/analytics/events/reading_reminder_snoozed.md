# reading_reminder_snoozed

**Tier:** P2 | **Domain:** Settings

Captures the user putting the daily reading reminder off. Tells how often the chosen hour is a bad moment to read, next to [notification_opened](notification_opened.md) and [day_read_toggled](day_read_toggled.md), the other two things the notification offers.

## When it fires

The user presses "Remind me later" on the reading reminder's notification, on Android, iOS or macOS.

## Trigger source

`core/reading_reminder/src/commonMain/kotlin/com/quare/bibleplanner/core/readingreminder/domain/usecase/impl/SnoozeReadingReminderUseCase.kt`, called on Android by `ReadingReminderSnoozeReceiver` and on iOS and macOS by `shared/src/appleMain/kotlin/com/quare/bibleplanner/notification/ReadingReminderResponses.kt`.

## Parameters

None beyond the standard context.

## Notes

- The reminder comes back an hour later, or at 23:45 when that hour goes past it, and only if the day is still unread. It has the same button, so one day can have several of these.
- It fires also when nothing comes back: pressed on the notification of a day that is over, or that was read meanwhile, or from 23:45 on.
- The app may not have been open.
- The Windows app's notification has no buttons, so it never fires there.
