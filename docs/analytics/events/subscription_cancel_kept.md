# subscription_cancel_kept

**Tier:** P0 | **Domain:** Monetization

Captures a subscriber who opened the cancel confirmation and chose to keep Pro: the retention the confirmation is for.

## When it fires

The user taps "Keep Pro" in the cancel confirmation.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnKeepProClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The current plan: `monthly` \| `annual` (from `ProPlanType`). |

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
