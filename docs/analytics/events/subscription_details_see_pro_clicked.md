# subscription_details_see_pro_clicked

**Tier:** P2 | **Domain:** Monetization

Captures a tap on "See Pro" in the subscription details, shown when there is no Pro subscription (it ended while the page was open).

## When it fires

The user taps "See Pro" and the paywall opens, with `subscription_details` as its source.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnSeeProClick`

## Parameters

None.

## Notes

- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
