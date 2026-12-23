# reading_reminder_settings_clicked

**Tier:** P2 | **Domain:** Settings

Captures the user going to the system's settings to allow notifications for the reading reminder.

## When it fires

The user taps "Open settings" in the reading reminder sheet, shown while notifications are off in the system.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/model/ReadingReminderUiEvent.kt` — `ReadingReminderUiEvent.OnOpenSettingsClick`, emitted automatically.

## Parameters

None beyond the standard context.

## Notes

- Coming back with notifications allowed turns the reminder on and fires [reading_reminder_toggled](reading_reminder_toggled.md).
