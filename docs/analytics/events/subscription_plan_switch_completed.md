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
| `result` | string | `scheduled` | `applied` (the store moved the subscription now: Google Play, or an upgrade to annual) \| `scheduled` (the App Store moves to monthly at the renewal) \| `canceled` (closed the store's sheet) \| `failed`. |

## Notes

- Google Play replaces the plan at once in both directions, so it reports `applied`: the annual plan is charged in full today with the unused monthly days added to the year (`CHARGE_FULL_PRICE`), the monthly one is first charged on the old renewal date (`WITHOUT_PRORATION`). In the App Store group the annual plan is a level above the monthly one, so Apple applies the move to annual at once (charged today, the rest of the month refunded) and the move to monthly at the renewal (`scheduled`). An upgrade always reports `applied`, even when RevenueCat reports the annual plan late; only a move to monthly the App Store hasn't applied yet reports `scheduled`.
- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
