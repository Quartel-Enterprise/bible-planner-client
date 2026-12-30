# in_app_review_requested

**Tier:** P2 | **Domain:** Reading

Fires when the app asks the platform for a native in-app review at a satisfying reading moment and the request is actually launched. Measures how often the gated review prompt reaches users and which achievement triggered it.

## When it fires

Right after a reading achievement crosses a milestone and the review policy allows a prompt: the app calls the platform in-app review API and the flow launches. Gated so it only ever fires:

- 3 days or more after the app was first opened. `StartReviewGracePeriod` records that moment once, when the app starts; an install from before it was recorded counts from the first time it runs a version that does.
- Once per app version, and 60 days or more after the last request.

An achievement the person did not just earn never asks: a plan switch and a sync that brings progress are left out for every trigger. Many days marked at once are left out of the streak and progress milestones (see [reading_streak_milestone](reading_streak_milestone.md) and [bible_progress_milestone](bible_progress_milestone.md)), but a book marked read as a whole is still a book completed.

## Trigger source

`core/review/src/commonMain/kotlin/com/quare/bibleplanner/core/review/domain/usecase/impl/RequestReviewIfNeededUseCase.kt`, invoked from the reading achievement call sites: `ReadingPlanViewModel` (streak and Bible-progress milestone crossings) and `BookDetailsViewModel` (a book reaching 100% read).

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `trigger` | string | `streak_milestone` | Which achievement surfaced the prompt: `streak_milestone` \| `progress_milestone` \| `book_completed` |

## Notes

- Fires on Android (Play In-App Review), on iOS, iPadOS and macOS (StoreKit) and, after 2.17.0, on Windows (the Microsoft Store), where `RequestInAppReview` is bound to a native request. On the web there is none, so nothing is recorded.
- Only fires when the request is actually made; if it can't be (no activity or an API error on Android, no active scene on iOS, an error of the Microsoft Store, a minimized window or an app not installed from its package on Windows) nothing is recorded and the prompt can be retried at the next milestone.
- The store decides whether the dialog appears. Apple shows it at most 3 times in 365 days, and Google has a quota it doesn't disclose. The Microsoft Store tells whether it did, and Windows only fires this event then, once the person closes the dialog, with a review or without one, or after five minutes with it still open.
- This is an automatic, contextual prompt — not the explicit "Rate the app" settings row. That row always leaves the app for the store and is tracked only by [profile_option_clicked](profile_option_clicked.md) with `option=rate_app`.
- Reaching the review flow does **not** mean the user left a review — Google's and Apple's review APIs never report whether the dialog was shown or acted upon.
- The achievements that trigger it are themselves tracked by [reading_streak_milestone](reading_streak_milestone.md), [bible_progress_milestone](bible_progress_milestone.md) and [book_completed](book_completed.md).
