# subscription_details_dismissed

**Tier:** P2 | **Domain:** Monetization

Captures the user closing the subscription details, which a Pro user opens from the profile to check, switch or cancel their plan.

## When it fires

User closes the subscription details (its close button, a swipe down on the sheet, a tap outside it, system back, or
Escape on the web). Once per page: a second close it reports is ignored.

Fires on every UI: Android's native sheet (or the panel beside the Profile on a wide screen), the SwiftUI sheet and the
React web app's dialog (`SubscriptionDetailsPresenter.handleClose`) all send `SubscriptionDetailsUiEvent.Dismiss`.

## Trigger source

`feature/subscription_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/subscriptiondetails/presentation/viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.Dismiss`

## Parameters

None.

## Notes

- Destination impression for the page itself is covered by [screen_view](screen_view.md) (`subscription_details`, `responsive`).
- Without an active subscription the page stays open and invites to the Pro instead of closing itself.
