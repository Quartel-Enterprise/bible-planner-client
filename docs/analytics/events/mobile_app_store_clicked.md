# mobile_app_store_clicked

**Tier:** P2 | **Domain:** Settings

Which store a computer's user opens from the dialog to get the phone app, instead of scanning its QR code.

## When it fires

User clicks App Store or Google Play in the dialog to get the phone app. The Mac offers the App Store alone: Apple's review refuses an app that names another mobile platform, so `play_store` only comes from the web.

## Trigger source

`feature/mobile_app/src/commonMain/kotlin/com/quare/bibleplanner/feature/mobileapp/presentation/viewmodel/MobileAppViewModel.kt` — `MobileAppUiEvent.StoreClick(store: RatingStore)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `store` | string | `play_store` | `play_store` (Google Play) or `app_store` (App Store) |

## Notes

- A scan of the QR code happens on the phone and isn't tracked: the code opens `web.bibleplanner.app/download`, which sends the phone to its store.
- The dialog stays open after the click, so one opening may log both stores.
- Related: [mobile_app_dismissed](mobile_app_dismissed.md), [mobile_app_callout_clicked](mobile_app_callout_clicked.md).
- Only the web and the Mac fire it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 from the web until it has an analytics service.
