# subscription_confirmation_dismissed

**Tier:** P2 | **Domain:** Monetization

Captures a plan switch or cancel confirmation closed without an answer.

## When it fires

The user closes the switch or cancel confirmation with "Not now", back, Escape or a tap outside it. Nothing is tracked when no confirmation is open.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnDialogDismiss`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `confirmation` | string | `confirm_cancel` | The confirmation closed: `confirm_plan_switch` \| `confirm_cancel`. |

## Notes

- "Keep Pro" in the cancel confirmation sends [subscription_cancel_kept](subscription_cancel_kept.md) instead.
- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
