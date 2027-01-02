# reading_reminder_offer_declined

**Tier:** P1 | **Domain:** DayReadingComplete

Captures the user declining the daily reading reminder offered at the end of a day's reading.

## When it fires

The user taps "No, thanks" in the offer of the day-reading-complete sheet.

## Trigger source

`feature/day_reading_complete/.../presentation/reminder/ReadingReminderOffer.kt` — `DayReadingCompleteUiEvent.OnReminderDeclineClick`, tracked by the tap that answers the offer.

## Parameters

None beyond the standard context.

## Notes

- At most once per device: an answered offer never comes back, and the reminder stays in Profile.
- Related: [reading_reminder_offer_shown](reading_reminder_offer_shown.md).
