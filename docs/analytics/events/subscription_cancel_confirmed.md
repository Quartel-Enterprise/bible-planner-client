# subscription_cancel_confirmed

**Tier:** P0 | **Domain:** Monetization

Captures the subscriber going on to the store to cancel, after seeing what they lose.

## When it fires

The user taps "Cancel on Google Play", "Cancel on the App Store" or "Cancel in the portal" in the confirmation, which opens the store's subscription page, Apple's subscriptions sheet or the website's customer portal. The cancellation itself finishes there, where the app can't see it.

## Trigger source

`feature/subscription_details/.../viewmodel/SubscriptionDetailsViewModel.kt` — `SubscriptionDetailsUiEvent.OnConfirmCancel`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | Where the subscription was bought: `play_store` \| `app_store` \| `web` (from `PurchaseStore`). |

## Notes

- Apple's sheet opens in the app on iOS and iPadOS, and on the Mac from macOS 27.3; earlier Macs open the App Store's subscriptions page.
- The native Android sheet, the SwiftUI sheet (iOS, iPadOS and macOS) and the web dialog all track it; the web binds `SilentAnalyticsService`, so nothing is sent from there yet.
