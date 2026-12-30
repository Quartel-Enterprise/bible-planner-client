# bible_progress_milestone

**Tier:** P2 | **Domain:** Reading

Derived milestone: overall Bible reading progress crossed a quarter threshold. Gives a coarse, plan-independent progression funnel (how many users ever reach 25%, 50%, ...).

## When it fires

When something the person marks read takes the verse-based overall progress across 25, 50, 75 or 100 percent — at most once per threshold.

It does not fire when a sync brings the progress, after signing in or while the app is open: the device it was read on already fired it, and counting it again on each device would inflate the funnel.

## Trigger source

`feature/reading_plan/src/commonMain/kotlin/com/quare/bibleplanner/feature/readingplan/domain/tracker/BibleProgressMilestoneTracker.kt`, called by `ReadingPlanViewModel` with every value of `CalculateBibleProgressUseCase` (`core/books`), a `Flow<Float>` in the 0–100 range (read verses / total verses). `OwnReadingMarks` (`core/books`) tells a mark made on this device from one a sync brought.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `percent` | int | `50` | Threshold crossed: `25` \| `50` \| `75` \| `100` |

## Notes

- A single bulk action (e.g. [book_read_toggled](book_read_toggled.md)) can cross several thresholds at once: it fires one event per threshold crossed, since the person did get that far. It is still no moment to ask for a store review: only a step of up to 1% of the Bible, just above the longest day of the plans, may ask for one, so a short book marked whole still may (see [in_app_review_requested](in_app_review_requested.md)).
- The tracker keeps the highest threshold in memory. Un-reading below a threshold and re-crossing it does not re-fire; only the progress going back to zero ([progress_reset_confirmed](progress_reset_confirmed.md)) starts over. After the app restarts, the first progress seen is only the starting point.
- Up to 2.17.0 the event also fired when a sync brought the progress of the account.
- Progress is verse-based, not chapter-based, so `percent=100` coincides with all chapters read; it usually accompanies [plan_completed](plan_completed.md).
