# reading_reminder_time_clicked

**Tier:** P2 | **Domain:** Settings

Captures the user opening the reminder's time picker.

## When it fires

The user taps the "Time" row of the reading reminder sheet.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/model/ReadingReminderUiEvent.kt` — `ReadingReminderUiEvent.OnTimeClick`, emitted automatically.

## Parameters

None beyond the standard context.

## Notes

- Never on the Mac, whose time is typed in the row itself, with no picker to open.
- Followed by [reading_reminder_time_changed](reading_reminder_time_changed.md) or [reading_reminder_time_dismissed](reading_reminder_time_dismissed.md).
