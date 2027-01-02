# reading_reminder_time_dismissed

**Tier:** P2 | **Domain:** Settings

Captures the user leaving the reminder's time picker without choosing a time.

## When it fires

The user cancels or dismisses the reminder's time picker. On the iPhone and iPad, the picker closes at the time it opened with.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/model/ReadingReminderUiEvent.kt` — `ReadingReminderUiEvent.OnTimePickerDismiss`, emitted automatically.

## Parameters

None beyond the standard context.

## Notes

- Never on the Mac, which has no picker.
- Pairs with [reading_reminder_time_changed](reading_reminder_time_changed.md), the confirmed outcome.
