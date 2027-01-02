# reading_reminder_toggled

**Tier:** P1 | **Domain:** Settings

Captures the user turning the daily reading reminder on or off. Tells how many people want to be reminded, and how many the notification permission stops.

## When it fires

The user flips the "Remind me every day" switch in Profile › Preferences › Reading reminder, or comes back from the system's notification settings, opened from that sheet, with notifications allowed.

## Trigger source

`feature/preferences/reading_reminder/.../presentation/viewmodel/ReadingReminderViewModel.kt` — `ReadingReminderUiEvent.OnToggleClick`, tracked once the permission is known, and `ReadingReminderUiEvent.OnResume` after `OnOpenSettingsClick`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the reminder ended up on |

## Notes

- Turning it on may ask for the notification permission. A refusal leaves the reminder off, so it reports `is_enabled = false`, next to a [notification_permission_result](notification_permission_result.md) with `is_granted = false`.
- With notifications off in the system the switch is disabled, and [reading_reminder_settings_clicked](reading_reminder_settings_clicked.md) is what the user can do.
- Turning it on from the offer at the end of a day's reading fires [reading_reminder_offer_accepted](reading_reminder_offer_accepted.md) instead.
