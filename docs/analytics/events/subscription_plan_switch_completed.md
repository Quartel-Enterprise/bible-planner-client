# subscription_plan_switch_completed

**Tier:** P0 | **Domain:** Monetization

Captures how a plan switch ended in the store: applied at once, scheduled for the renewal, canceled in the store's sheet, or failed.

## When it fires

The store answers a confirmed switch made in an app (Google Play, App Store). Not sent for the website, whose portal makes the change outside the app.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnConfirmPlanSwitch`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The plan it switches to: `monthly` \| `annual` (from `ProPlanType`). |
| `result` | string | `scheduled` | `applied` (the store moved the subscription now: Google Play, or an App Store upgrade) \| `scheduled` (the App Store moves it at the renewal) \| `canceled` (closed the store's sheet) \| `failed`. |

## Notes

- Google Play replaces the plan at once and charges the new one on the old renewal date (`WITHOUT_PRORATION`), so it reports `applied`. The App Store applies it at once only for a plan of a higher level in the subscription group, and otherwise at the renewal.
- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
