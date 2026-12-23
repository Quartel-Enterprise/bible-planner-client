# reading_reminder_time_changed

**Tier:** P2 | **Domain:** Settings

Captures the hour the user wants to be reminded at.

## When it fires

The user confirms a time in the reminder's time picker.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/model/ReadingReminderUiEvent.kt` — `ReadingReminderUiEvent.OnTimeSelected`, emitted automatically.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `hour` | int | `7` | Hour of the day chosen, 0 to 23 |

## Notes

- The time can be chosen with the reminder off; it is kept for when it is turned on.
- The minutes are left out: the hour already tells when people read.
