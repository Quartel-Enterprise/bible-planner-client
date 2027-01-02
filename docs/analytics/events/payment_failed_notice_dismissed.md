# payment_failed_notice_dismissed

**Tier:** P2 | **Domain:** Monetization

Captures a subscriber closing the notice about a renewal that couldn't be charged without going to fix it. The warning stays in the Profile and in the subscription details.

## When it fires

The user taps "Not now", or closes the notice with back, Escape or a tap outside where the platform allows it. Only the first close counts.

## Trigger source

`feature/payment_failed/.../PaymentFailedViewModel.kt` — `PaymentFailedUiEvent.OnDismiss`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Denominator: [payment_failed_warning_shown](payment_failed_warning_shown.md) with `source=startup`. The notice closes by itself, with no event, when the payment goes through while it is open.
