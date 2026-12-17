# subscription_plan_change_undone

**Tier:** P1 | **Domain:** Monetization

Captures a subscriber undoing a plan switch scheduled for the renewal.

## When it fires

The user taps "Undo change" on a scheduled switch and the store takes the current plan back. Only the App Store schedules switches, so only Apple devices send it.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnUndoPlanChangeClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The plan kept: `monthly` \| `annual` (from `ProPlanType`). |

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
