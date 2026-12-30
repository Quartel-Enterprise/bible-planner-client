# rate_app_store_clicked

**Tier:** P2 | **Domain:** Settings

Which store a web user goes to after "Rate the app": the web has no store of its own, so it asks.

## When it fires

User picks a store in the "Rate the app" dialog of the web's Profile tab.

## Trigger source

`feature/profile/src/commonMain/kotlin/com/quare/bibleplanner/feature/profile/presentation/viewmodel/ProfileViewModel.kt` — `ProfileUiEvent.OnRatingStoreClick(store: RatingStore)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | `play_store` (Google Play) or `app_store` (App Store) |

## Notes

- The dialog opens from [profile_option_clicked](profile_option_clicked.md) with `option=rate_app`. The apps open their own store from that tap, with no dialog.
- The App Store link asks for the review form (`action=write-review`), but Apple's site drops the parameter: a browser that opens the page itself shows the listing, and only one that hands the link to the App Store app can reach the form.
- Logged once per chooser opening: the ViewModel ignores, and doesn't log, a click or dismissal that arrives after the chooser closed.
- Only the web fires it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 until the web has an analytics service.
