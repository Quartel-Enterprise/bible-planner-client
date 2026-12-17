# subscription_cancel_clicked

**Tier:** P0 | **Domain:** Monetization

Captures cancellation intent: the subscriber asking to cancel, before the confirmation that lists what they lose.

## When it fires

The user taps "Cancel subscription" in the subscription details and the confirmation opens. It only shows for a subscription this app's store or the website's portal can cancel, while it renews; offline or while a change runs it is off and nothing is tracked.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnCancelSubscriptionClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The current plan: `monthly` \| `annual` (from `ProPlanType`). |

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
