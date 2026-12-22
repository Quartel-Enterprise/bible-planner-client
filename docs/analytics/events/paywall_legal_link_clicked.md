# paywall_legal_link_clicked

**Tier:** P2 | **Domain:** Monetization

Counts how often people open the Terms of Service or the Privacy Policy from the paywall, the links the stores ask a subscription screen to carry.

## When it fires

The user taps "Terms of Service" or "Privacy Policy" under the paywall's Subscribe button.

## Trigger source

`feature/paywall/.../viewmodel/PaywallViewModel.kt` — `PaywallUiEvent.OnLegalLinkClick(link)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `terms_of_service` | The link tapped: `terms_of_service` \| `privacy_policy` (from `PaywallLegalLink`) |

## Notes

- Fires only when the page is opened: a second tap within a second of the first, on either link, opens nothing and is not tracked. In the apps, neither is a tap while a purchase or a restore is running.
- The apps open the text on a screen of their own ([screen_view](screen_view.md) `legal_document`); the web opens the site's page in another tab.
- The same texts open from the Profile tab ([profile_option_clicked](profile_option_clicked.md)) and the login sheet ([login_legal_link_clicked](login_legal_link_clicked.md)).
- The native Android paywall, the SwiftUI one (iOS, iPadOS, macOS) and the web paywall track it, though the web binds `SilentAnalyticsService`, so nothing is sent from there yet. On the web the links keep their address, so one the browser opens itself (from its menu, with a middle click or a modifier key) is not tracked.
