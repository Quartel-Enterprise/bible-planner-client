# mobile_app_dismissed

**Tier:** P3 | **Domain:** Settings

Captures the user closing the dialog to get the phone app.

## When it fires

User closes the dialog to get the phone app (its X, Escape, a click outside, or a swipe down on the Mac's sheet).

## Trigger source

`feature/mobile_app/src/commonMain/kotlin/com/quare/bibleplanner/feature/mobileapp/presentation/viewmodel/MobileAppViewModel.kt` — `MobileAppUiEvent.Dismiss`

## Parameters

None.

## Notes

- Destination impression for the dialog itself is covered by [screen_view](screen_view.md) (`mobile_app`, `dialog`).
- Related: [mobile_app_store_clicked](mobile_app_store_clicked.md).
- Only the web and the Mac fire it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 from the web until it has an analytics service.
