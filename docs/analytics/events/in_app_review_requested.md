# in_app_review_requested

**Tier:** P2 | **Domain:** Reading

Fires when the app asks the platform for a native in-app review at a satisfying reading moment and the request is actually launched. Measures how often the gated review prompt reaches users and which achievement triggered it.

## When it fires

About 2 seconds after an achievement, when the review policy allows a prompt and the app calls the platform in-app review API. The achievements:

| `trigger` | The moment |
|---|---|
| `day_completed` | The person closes the sheet or banner that celebrates the day's reading, from the 3rd day read of the selected plan on. With the study suggestion turned off nothing is shown to close, so the day itself is the moment. Only while they stay in the reader: going on to the study, the paywall or the login asks nothing. |
| `book_completed` | A book becomes fully read, whichever screen it is marked from: the reader, the plan, the day screen or the book's own page. In an app that draws the finale, once the book's finale is over or, with no moment for it, right away. |
| `streak_milestone` | [reading_streak_milestone](reading_streak_milestone.md). |
| `progress_milestone` | [bible_progress_milestone](bible_progress_milestone.md), for a step of up to 1% of the Bible. |

An achievement the person did not just earn never asks: a plan switch and a sync that brings progress are left out for every trigger. So is a day marked from a reading reminder's button, since the person isn't looking at the app's own screen. Many days marked at once are left out of the streak and progress milestones, but a book marked read as a whole is still a book completed.

The policy allows it:

- 3 days or more after the app was first opened. `StartReviewGracePeriod` records that moment once, when the app starts; an install from before it was recorded counts from the first time it runs a version that does.
- Once per app version, and 60 days or more after the last request. Achievements that come together, such as a chapter that ends a day and a book, ask once.
- When nothing got in the way during the visit: an update prompt, a login nudge or warning, a paywall or another offer of Pro, or a failure shown to the person. A visit ends after 30 minutes away from the app.
- When no app update is waiting to be installed (`CheckForUpdate`).
- When nothing else was opened and the app was not left during the 2 seconds, with the day's celebration and the book's finale closed. Switching between the main tabs is not noticed: they are one entry of the back stack.

An achievement that isn't allowed to ask is not saved for later: the next one tries again.

## Trigger source

`core/review/src/commonMain/kotlin/com/quare/bibleplanner/core/review/domain/usecase/impl/RequestReviewIfNeededUseCase.kt`, called by:

- `DayCompletionReviewRequester` (`feature/read`) for `day_completed`. It follows the back stack, since the sheet can be closed without its ViewModel knowing.
- `ObserveReviewMomentsUseCase` (`core/review`) for `book_completed`, told by `BookCompletionNotifier` where [book_completed](book_completed.md) fires or, while the finales show, by `BookFinales.settledBooks`. It runs from the app's start and also follows what gets in the way.
- `ReadingPlanViewModel` for the two milestones.

`IsReviewMomentCalmUseCase` holds the rules about the moment, and `ShouldRequestReviewUseCase` the ones about time and version.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `trigger` | string | `streak_milestone` | Which achievement surfaced the prompt: `streak_milestone` \| `progress_milestone` \| `book_completed` \| `day_completed` |

## Notes

- Fires on Android (Play In-App Review), on iOS, iPadOS and macOS (StoreKit) and, after 2.17.0, on Windows (the Microsoft Store), where `RequestInAppReview` is bound to a native request. On the web there is none, so nothing is recorded.
- Only fires when the request is actually made; if it can't be (no activity or an API error on Android, no active scene on iOS, an error of the Microsoft Store, a minimized window or an app not installed from its package on Windows) nothing is recorded and the prompt can be retried at the next milestone.
- The store decides whether the dialog appears. Apple shows it at most 3 times in 365 days, and Google has a quota it doesn't disclose. The Microsoft Store tells whether it did, and Windows only fires this event then, once the person closes the dialog, with a review or without one, or after 20 seconds with it still open.
- The failures that count are the events in `failureEventsShown` (`core/review/.../domain/ReviewInterruptions.kt`), plus the offline notice of the day's celebration. A new failure event the person sees goes in that list. An error with no event, such as a chapter whose text is missing, is not noticed.
- This is an automatic, contextual prompt — not the explicit "Rate the app" settings row. That row always leaves the app for the store and is tracked only by [profile_option_clicked](profile_option_clicked.md) with `option=rate_app`.
- Reaching the review flow does **not** mean the user left a review — Google's and Apple's review APIs never report whether the dialog was shown or acted upon.
- The achievements that trigger it are themselves tracked by [reading_streak_milestone](reading_streak_milestone.md), [bible_progress_milestone](bible_progress_milestone.md) and [book_completed](book_completed.md).
