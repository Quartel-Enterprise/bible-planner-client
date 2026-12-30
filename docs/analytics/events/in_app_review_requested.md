# in_app_review_requested

**Tier:** P2 | **Domain:** Reading

Fires when the app asks the platform for a native in-app review at a satisfying reading moment and the request is actually launched. Measures how often the gated review prompt reaches users and which achievement triggered it.

## When it fires

Right after a reading achievement crosses a milestone and the review policy allows a prompt: the app calls the platform in-app review API and the flow launches. Gated so it only ever fires once the post-install grace period has elapsed, once per app version, and outside the cross-version cooldown.

## Trigger source

`core/review/src/commonMain/kotlin/com/quare/bibleplanner/core/review/domain/usecase/impl/RequestReviewIfNeededUseCase.kt`, invoked from the reading achievement call sites: `ReadingPlanViewModel` (streak and Bible-progress milestone crossings) and `BookDetailsViewModel` (a book reaching 100% read).

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `trigger` | string | `streak_milestone` | Which achievement surfaced the prompt: `streak_milestone` \| `progress_milestone` \| `book_completed` |

## Notes

- Only fires when the native review flow actually launches; if the platform cannot show it (no activity or an API error on Android, an error of the Microsoft Store on Windows, or a Windows app not installed from its package) nothing is recorded and the prompt can be retried at the next milestone.
- This is an automatic, contextual prompt — not the explicit "Rate the app" settings row. That row always leaves the app for the store and is tracked only by [profile_option_clicked](profile_option_clicked.md) with `option=rate_app`.
- Reaching the review flow does **not** mean the user left a review — Google's and Apple's review APIs never report whether the dialog was shown or acted upon. The Microsoft Store's tells whether it was shown, and only then does Windows fire this event, once the person closes the dialog, with a review or without one, or after five minutes with it still open. Windows fires it only after 2.17.0.
- The achievements that trigger it are themselves tracked by [reading_streak_milestone](reading_streak_milestone.md), [bible_progress_milestone](bible_progress_milestone.md) and [book_completed](book_completed.md).
