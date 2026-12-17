# subscription_plan_switch_confirmed

**Tier:** P1 | **Domain:** Monetization

Captures the subscriber confirming a plan switch, the step between the click and the store's own purchase sheet.

## When it fires

The user confirms the switch ("Confirm change", or "Open portal" on the website). In an app the store's purchase sheet opens next; on the website the customer portal opens in a new tab.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnConfirmPlanSwitch`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The plan it switches to: `monthly` \| `annual` (from `ProPlanType`). |
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` \| `web` (from `PurchaseStore`). |

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
