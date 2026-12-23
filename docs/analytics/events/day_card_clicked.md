# day_card_clicked

**Tier:** P2 | **Domain:** Reading

Captures tapping a day card on the reading plan screen to open that day. Click-through on the day card is a distinct funnel signal from the resulting Day screen impression, so it is tracked separately from `screen_view`.

## When it fires

User taps a day card in the reading plan list, or "Day 87 of 365" on the watch's Today screen. The hero's primary button opens the reader instead and fires [plan_resume_reading_clicked](plan_resume_reading_clicked.md).

## Trigger source

- `feature/reading_plan/src/commonMain/kotlin/com/quare/bibleplanner/feature/readingplan/presentation/viewmodel/ReadingPlanViewModel.kt` — `ReadingPlanUiEvent.OnDayClick`
- `core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/presentation/today/WatchTodayPresenter.kt` — `WatchTodayUiEvent.OnDayClick` (`source=watch_today`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `week_number` | int | `12` | 1-based week of the tapped day |
| `day_number` | int | `3` | 1-based day within the week |
| `source` | string | `watch_today` | Only on the watch |

## Notes

- The subsequent Day screen impression is separately captured by [screen_view](screen_view.md); this event only covers the card tap itself.
- Distinct from [day_read_toggled](day_read_toggled.md), which marks the day as read via the checkbox, not the card tap.
- Before the first release after 2.15.0 (Dec/26), the hero's filled button outside the behind mode fired this event too; it now fires [plan_resume_reading_clicked](plan_resume_reading_clicked.md).
