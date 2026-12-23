# plan_resume_reading_clicked

**Tier:** P2 | **Domain:** Books

Captures tapping the primary button of the reading-plan hero (Start reading, Read now, Read ahead, Continue reading, or Resume reading when behind). The tap opens the reader at the first unread chapter of the hero's day (its first chapter when none is unread), so it is a distinct funnel signal from a day card tap that opens the Day screen.

## When it fires

User taps the primary button of the hero card on the reading-plan screen, in any plan mode but done (which has no button), or, on the watch, "Read", which also opens the reader at the first unread chapter, or "Read ahead", which opens the next day's passages.

## Trigger source

- `feature/reading_plan/src/commonMain/kotlin/com/quare/bibleplanner/feature/readingplan/presentation/viewmodel/ReadingPlanViewModel.kt` — `ReadingPlanUiEvent.OnResumeReadingClick`
- `core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/presentation/today/WatchTodayPresenter.kt` — `WatchTodayUiEvent.OnReadClick` and `OnReadAheadClick` (`source=watch_today`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `week_number` | int | `12` | 1-based week of the day being resumed |
| `day_number` | int | `3` | 1-based day within the week |
| `source` | string | `watch_today` | Only on the watch |
| `destination` | string | `read` | Only on the watch: `read` for "Read", `day` for "Read ahead" |

## Notes

- Opens the reader directly; the Day screen is skipped, so [day_card_clicked](day_card_clicked.md) is not fired for this tap.
- Falls back to opening the Day screen when the first unread chapter cannot be resolved.
- Related: [plan_shortcut_used](plan_shortcut_used.md).
- Before the first release after 2.15.0 (Dec/26), the hero's button outside the behind mode opened the Day screen and counted as [day_card_clicked](day_card_clicked.md), so this event rises and that one drops across that release.
