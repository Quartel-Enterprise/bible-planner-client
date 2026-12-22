# login_legal_link_clicked

**Tier:** P2 | **Domain:** Auth

Counts how often people read the Terms of Service or the Privacy Policy before signing in.

## When it fires

The user taps "Terms of Service" or "Privacy Policy" in the agreement at the end of the login sheet.

## Trigger source

`feature/login/src/commonMain/kotlin/com/quare/bibleplanner/feature/login/presentation/LoginViewModel.kt` — `LoginUiEvent.LegalLinkClick(page)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `page` | string | `privacy` | The text opened: `privacy` \| `terms` (from `LegalPage`) |

## Notes

- Fires only when the text opens: a tap while a sign-in is running opens nothing and isn't tracked.
- The same texts open from the Profile tab ([profile_option_clicked](profile_option_clicked.md)) and the paywall ([paywall_legal_link_clicked](paywall_legal_link_clicked.md)).
- Android, iOS, iPadOS and macOS only: on the web the links are plain links to the site's pages.
