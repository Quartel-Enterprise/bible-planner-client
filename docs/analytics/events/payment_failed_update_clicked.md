# payment_failed_update_clicked

**Tier:** P0 | **Domain:** Monetization

Captures a subscriber whose renewal couldn't be charged going to fix it. Over [payment_failed_warning_shown](payment_failed_warning_shown.md) it tells whether the warning recovers subscriptions.

## When it fires

The user taps "Update payment" and the page where the payment is changed opens: the subscription's page on Google Play, Apple's payment page (Apple's account page off Apple's devices) or the website's customer portal. The notice's button also fires it as "See subscription", when a website subscription has no portal to open; a notice brought back before the store answers opens that page with no event. In the subscription details, a second tap within a second is ignored and not tracked.

## Trigger source

- `feature/payment_failed/.../PaymentFailedViewModel.kt` — `PaymentFailedUiEvent.OnUpdatePaymentClick`
- `feature/subscription_details/.../SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnUpdatePaymentClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `startup` | Where it was tapped: `startup` \| `subscription_details` (from `PaymentFailedSource`). |
| `store` | string | `web` | Where the subscription was bought: `play_store` \| `app_store` \| `web` \| `none` (from `PurchaseStore`). |
| `is_pro` | string | `"true"` | `"true"` while the store still waits for the payment, `"false"` once Pro ended because of it. |

## Notes

- The Profile's row only opens the subscription details, which [pro_card_clicked](pro_card_clicked.md) tracks.
- Whether the payment went through is known by the store alone: RevenueCat has the recovered renewal.
