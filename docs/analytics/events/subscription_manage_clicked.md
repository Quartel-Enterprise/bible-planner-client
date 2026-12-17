# subscription_manage_clicked

**Tier:** P1 | **Domain:** Monetization

Captures a Pro user asking to manage their subscription from the subscription details, the only path the app offers toward changing or cancelling the plan. A rise here ahead of a drop in renewals points at churn before the store reports it.

## When it fires

The user taps a button in the subscription details that opens where the subscription is managed, and the ViewModel opens it: "Reactivate subscription" on a canceled plan this app's store or the website's portal sells, or, for a subscription bought elsewhere, "Open Google Play" (its page opens on the web too), "Open Apple subscriptions" (the other Apple app's subscription, on an Apple device) or "Manage on the website" (its customer portal). A second tap within a second is ignored and not tracked.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnManageSubscriptionClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` \| `web` (from `PurchaseStore`). |

## Notes

- Switching plans and canceling have their own events ([subscription_plan_switch_clicked](subscription_plan_switch_clicked.md), [subscription_cancel_clicked](subscription_cancel_clicked.md)).
- A Google Play subscription opens its own page (with its subscription ID); an App Store one opens Apple's subscriptions sheet in the app (on the Mac from macOS 27.3, the App Store's page before). A subscription granted by the team, or one from the App Store seen off Apple's devices, has nothing to open, so nothing is tracked.
- The native Android sheet, the SwiftUI sheet and the web dialog track it, though the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
