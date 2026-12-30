# reading_streak_milestone

**Tier:** P2 | **Domain:** Reading

Derived milestone: the user's consecutive-day reading streak hit a notable length. Habit strength is the best retention predictor this app has, so streak milestones segment engaged users.

## When it fires

When the person reads the day that takes the streak of the selected plan to 7, 30, 100 or 365 consecutive days — at most once per threshold per plan, until no day is read.

It does not fire when the streak grows for any other reason, since none is a habit the person just reached:

- another plan, with a longer streak, is selected;
- a sync brings days read on another device, after signing in or while the app is open (the device they were read on fires it);
- many days are marked at once, as marking a whole book read does.

## Trigger source

`feature/reading_plan/src/commonMain/kotlin/com/quare/bibleplanner/feature/readingplan/domain/tracker/ReadingStreakMilestoneTracker.kt`, called by `ReadingPlanViewModel` with the stored days of the selected plan whenever they change. The streak is `readingStreak` (`core/plan/src/commonMain/kotlin/com/quare/bibleplanner/core/plan/domain/ReadingStreak.kt`). The tracker fires when exactly one more day is read than before, in the same plan, and `OwnReadingMarks` (`core/books`) says the person has just marked something read on this device.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `streak_days` | int | `30` | Threshold reached: `7` \| `30` \| `100` \| `365` |

## Notes

- The tracker keeps, in memory, the highest threshold each plan reached. It starts over only when the plan is left with no day read, as deleting the progress does: unmarking a day and marking it again fires nothing. A threshold crossed for one of the reasons above counts as reached, so the next day read doesn't fire it late.
- After the app restarts, the first streak seen is only the starting point.
- Once the plan screen has been shown, its ViewModel observes the days for as long as the app is open, so a day finished in the reader or in the day screen fires it too. A day marked from a reminder's button doesn't, since it is no mark made in the app (`OwnReadingMarks.markOutsideApp`), nor one marked on the watch.
- Up to 2.17.0 the event also fired on plan switches, syncs and bulk marks, several times per threshold, so older numbers are inflated.
- A milestone may ask for a store review: see [in_app_review_requested](in_app_review_requested.md).
- Related: [day_read_toggled](day_read_toggled.md) is the action that extends a streak.
