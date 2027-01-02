# reading_reminder_offer_accepted

**Tier:** P1 | **Domain:** DayReadingComplete

Captures the user accepting the daily reading reminder offered at the end of a day's reading, and whether it ended up on.

## When it fires

The user taps "Turn on reminder" in the day-reading-complete sheet, once the notification permission is known.

## Trigger source

`feature/day_reading_complete/.../presentation/reminder/ReadingReminderOffer.kt` — `DayReadingCompleteUiEvent.OnReminderAcceptClick`, tracked once the system has answered.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the reminder ended up on |

## Notes

- Accepting may ask for the notification permission. A refusal leaves the reminder off, so it reports `is_enabled = false`, next to a [notification_permission_result](notification_permission_result.md) with `is_granted = false`.
- It doesn't fire [reading_reminder_toggled](reading_reminder_toggled.md), which is the reminder's own sheet: the people who turned the reminder on are both events with `is_enabled = true`.
- At most once per device: an answered offer never comes back.
