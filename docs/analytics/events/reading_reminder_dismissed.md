# reading_reminder_dismissed

**Tier:** P2 | **Domain:** Settings

Captures the user closing the reading reminder sheet.

## When it fires

The user closes the Profile › Preferences › Reading reminder sheet via its close affordances.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/model/ReadingReminderUiEvent.kt` — `ReadingReminderUiEvent.OnDismiss`, emitted automatically.

## Parameters

None beyond the standard context.

## Notes

- The sheet applies changes immediately, so a dismissal after [reading_reminder_toggled](reading_reminder_toggled.md) or [reading_reminder_time_changed](reading_reminder_time_changed.md) is a completed configuration, not an abandonment.
