# reading_reminder_offer_shown

**Tier:** P1 | **Domain:** DayReadingComplete

Captures the daily reading reminder being offered at the end of a day's reading. Denominator for how many people accept or decline it.

## When it fires

The day-reading-complete sheet shows the offer, at most once per opening of the sheet. Only on Android, iPhone, iPad and Windows, while the reminder is off, notifications aren't blocked in the system, and the offer was never answered on this device.

## Trigger source

`feature/day_reading_complete/.../presentation/reminder/ReadingReminderOffer.kt` — `load()`, called by `DayReadingCompleteViewModel` once the day has loaded.

## Parameters

None beyond the standard context.

## Notes

- It means the sheet has the offer, not that it was seen: with large text or on a small screen the card, the last one of the sheet, may need a scroll.
- The reader's banner doesn't offer the reminder, so it never fires this event.
- Closing the sheet without answering keeps the offer for the next completed day, so one person can see it more than once.
- Funnel: `reading_reminder_offer_shown` → [reading_reminder_offer_accepted](reading_reminder_offer_accepted.md) or [reading_reminder_offer_declined](reading_reminder_offer_declined.md).
