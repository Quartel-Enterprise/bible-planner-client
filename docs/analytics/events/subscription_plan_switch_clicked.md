# subscription_plan_switch_clicked

**Tier:** P1 | **Domain:** Monetization

Captures interest in switching between the monthly and annual Pro plans, before the confirmation.

## When it fires

The user taps "Switch to annual" or "Switch to monthly" in the subscription details and the confirmation opens. It only shows for a subscription this app's store (or, on the web, the website's portal) can change, while it renews and no change waits for the renewal; offline or while a change runs the button is off and nothing is tracked.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnSwitchPlanClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The plan it switches to: `monthly` \| `annual` (from `ProPlanType`). |

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
