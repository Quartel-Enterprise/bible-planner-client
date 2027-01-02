# payment_failed_warning_shown

**Tier:** P1 | **Domain:** Monetization

Captures a subscriber seeing that the renewal of their Pro subscription couldn't be charged. It is the denominator of the recovery funnel: how many people are told, and how many go on to update the payment.

## When it fires

Once per failed renewal on each surface that says it: the notice shown once over the app (`startup`), the Pro row of the Profile (`profile`) and the subscription details (`subscription_details`). The same failure seen again by the same screen isn't counted again until the screen is opened anew; the notice is counted once per failure on the device.

## Trigger source

- `feature/payment_failed/.../ObservePaymentFailedNoticeUseCase.kt`, which opens `PaymentFailedNavRoute`. Not a ViewModel `UiEvent`.
- `feature/profile/.../ProfileViewModel.kt` and `feature/subscription_details/.../SubscriptionDetailsViewModel.kt`, as the state with the failed payment is first built.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `profile` | Where it was seen: `startup` \| `profile` \| `subscription_details` (from `PaymentFailedSource`). |
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` \| `web` \| `none` (from `PurchaseStore`). |
| `is_pro` | string | `"true"` | `"true"` while the store still waits for the payment, `"false"` once Pro ended because of it. |

## Notes

- The notice is also visible as `screen_view` with `screen_name=payment_failed`.
- A subscription that ended more than 60 days ago no longer counts as a failed payment, so nobody is told about it.
- The Windows app shows none of these yet, though its Profile and subscription ViewModels, which it shares, still track `profile` and `subscription_details`.
- Outcomes: [payment_failed_update_clicked](payment_failed_update_clicked.md), [payment_failed_notice_dismissed](payment_failed_notice_dismissed.md).
