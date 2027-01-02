# day_read_toggled

**Tier:** P1 | **Domain:** Reading

Captures marking a whole plan day as read (or unread). Together with [chapter_read_toggled](chapter_read_toggled.md) it measures how users actually progress: day-level bulk checks vs chapter-by-chapter reading.

## When it fires

User taps the read checkbox on a day row in the reading plan list, taps the day-level read toggle on the Day screen, taps "Mark as read" on the reading reminder's notification or on the home screen widget, or taps "Mark as read" on the watch's Today screen, on its Tile (Wear OS) or on its Smart Stack widget (Apple Watch). On Wear OS the button of Today and of the Tile says "Mark read".

## Trigger source

- `feature/reading_plan/src/commonMain/kotlin/com/quare/bibleplanner/feature/readingplan/presentation/viewmodel/ReadingPlanViewModel.kt` — `ReadingPlanUiEvent.OnDayReadClick` (`source=plan_list`)
- `feature/day/src/commonMain/kotlin/com/quare/bibleplanner/feature/day/presentation/viewmodel/DayViewModel.kt` — `DayUiEvent.OnDayReadToggle` (`source=day_screen`)
- `core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/presentation/today/WatchTodayPresenter.kt` — `WatchTodayUiEvent.OnMarkAsReadClick` (`source=watch_today`)
- `core/today_reading/src/commonMain/kotlin/com/quare/bibleplanner/core/todayreading/domain/usecase/impl/MarkDueDayReadUseCase.kt` — called by `WatchGlancePresenter.markIfStillDue` in `core/watch`, the Wear OS Tile and the Apple Watch's Smart Stack widget (`source=watch_glance`)
- `core/reading_reminder/src/commonMain/kotlin/com/quare/bibleplanner/core/readingreminder/domain/usecase/impl/MarkReminderDayReadUseCase.kt` (`source=reading_reminder`)
- `core/today_reading/src/commonMain/kotlin/com/quare/bibleplanner/core/todayreading/domain/usecase/impl/MarkTodayWidgetDayUseCase.kt` — through `MarkDueDayReadUseCase`, the home screen widget (`source=home_widget`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `plan_type` | string | `chronological` | Active reading plan |
| `week_number` | int | `12` | 1-based week within the plan |
| `day_number` | int | `3` | 1-based day within the week |
| `is_read` | string | `"true"` | New read status after the toggle |
| `source` | string | `plan_list` \| `day_screen` \| `watch_today` \| `watch_glance` \| `reading_reminder` \| `home_widget` | Which surface triggered the toggle |

## Notes

- From the notification the day is always set as read, never flipped, so `source=reading_reminder` always carries `is_read = true`, and the app may not have been open. The same goes for `source=home_widget`.
- Marking a day read marks all its passages read; do not additionally fire [chapter_read_toggled](chapter_read_toggled.md) per chapter — this event covers the bulk action.
- If the toggle completes the week, [week_completed](week_completed.md) fires; if it completes the plan, [plan_completed](plan_completed.md).
- The plan list applies an optimistic override (`pendingReadOverrides`) before persistence; log on the user action, not on flow reconciliation, to avoid duplicates.
