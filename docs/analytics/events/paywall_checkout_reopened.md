# paywall_checkout_reopened

**Tier:** P2 | **Domain:** Monetization

Counts how often people ask for the browser checkout again while the paywall waits for it. Against [purchase_started](purchase_started.md) on the same `store`, it shows how often the checkout tab is lost before the payment.

## When it fires

The user taps "Open again" on the paywall's "finish in the browser" notice, shown on the web while a purchase waits for its browser checkout.

## Trigger source

`feature/paywall/.../viewmodel/PaywallViewModel.kt` — `PaywallUiEvent.OnReopenCheckoutClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `subscription_plan` | string | `annual` | The plan of the waiting purchase: `monthly` \| `annual` |
| `store` | string | `web` | Where the purchase is paid: `web` (`desktop` only from the `jvm` target on Linux or Windows, which ships nowhere) |

## Notes

- Only the web paywall has the "Open again" button; the Mac buys through the Mac App Store's own sheet since it moved off the browser checkout. The web tracks nothing yet (it binds a silent analytics service), so its taps reach GA4 only once web analytics is on.
- Fires only when the tap opens the checkout: a tap with no purchase waiting, during a restore, or within a second of the previous one is ignored and not tracked. Neither is a tap whose checkout could not be opened (no signed-in user, purchases disabled): that one shows the paywall's error message instead.
- It never starts a second purchase: the first one keeps waiting for the same checkout.
- The stores' own purchase sheets (Google Play, App Store, Mac App Store) have nothing to open again, so the notice is not shown there.
