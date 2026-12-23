# chapter_read_toggled

**Tier:** P1 | **Domain:** Reading

Captures the atomic unit of reading progress: marking a single chapter as read (or unread). This is the highest-frequency progress event and feeds every derived completion metric (book, week, plan, Bible progress).

## When it fires

User taps the read toggle in the chapter reader, or taps a chapter checkbox on the Day screen, on the phone or on the watch.

## Trigger source

- `feature/read/src/commonMain/kotlin/com/quare/bibleplanner/feature/read/presentation/ReadViewModel.kt` — `ReadUiEvent.ToggleReadStatus` (`source=reader`)
- `feature/read/src/commonMain/kotlin/com/quare/bibleplanner/feature/read/presentation/ReadViewModel.kt` — `ReadUiEvent.OnListeningMarkReadClick` (`source=listening_offer`), from the offer shown after a chapter was heard to the end
- `feature/day/src/commonMain/kotlin/com/quare/bibleplanner/feature/day/presentation/viewmodel/DayViewModel.kt` — `DayUiEvent.OnChapterCheckboxClick` (`source=day_screen`)
- `core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/domain/usecase/MarkDayPassageUseCase.kt` — `WatchDayUiEvent.OnPassageReadToggle` (`source=watch_day`), `WatchReaderUiEvent.OnReadToggle` (`source=watch_reader`) and `WatchListeningUiEvent.OnMarkAsReadClick` (`source=watch_listening`), the offer at the end of a chapter heard

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `genesis` | Book the chapter belongs to |
| `chapter_number` | int | `5` | 1-based chapter within the book |
| `is_read` | string | `"true"` | New read status after the toggle |
| `source` | string | `reader` \| `listening_offer` \| `day_screen` \| `watch_day` \| `watch_reader` \| `watch_listening` | Which surface triggered the toggle |
| `plan_type` | string | `chronological` | Only when `source` is `day_screen`, `watch_day`, `watch_reader` or `watch_listening` |
| `week_number` | int | `12` | Only when `source` is `day_screen`, `watch_day`, `watch_reader` or `watch_listening` |
| `day_number` | int | `3` | Only when `source` is `day_screen`, `watch_day`, `watch_reader` or `watch_listening` |

## Notes

- On the Day screen the checkbox carries an `UpdateReadStatusOfPassageStrategy`: the `Chapter` strategy toggles one chapter, but the `EntireBook` strategy toggles a whole single-book passage at once — log one event per chapter affected, or treat the `EntireBook` case as [book_read_toggled](book_read_toggled.md) instead of inflating chapter counts.
- A toggle that completes a book must also fire [book_completed](book_completed.md); it can cascade into [week_completed](week_completed.md), [plan_completed](plan_completed.md) and [bible_progress_milestone](bible_progress_milestone.md).
- Do not log the failure path (`toggleChapterReadStatus().onFailure` shows a snackbar and rolls back).
