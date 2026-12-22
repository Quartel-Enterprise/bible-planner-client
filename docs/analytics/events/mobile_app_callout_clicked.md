# mobile_app_callout_clicked

**Tier:** P2 | **Domain:** Settings

How often the sidebar's callout brings a computer's user to the dialog to get the phone app.

## When it fires

User clicks the callout at the end of the sidebar, on the web's desktop layout or on the Mac.

## Trigger source

`feature/main/src/commonMain/kotlin/com/quare/bibleplanner/feature/main/presentation/viewmodel/MainScreenViewModel.kt` — `MainScreenUiEvent.MobileAppCalloutClicked`

## Parameters

None.

## Notes

- The dialog it opens is covered by [screen_view](screen_view.md) (`mobile_app`, `dialog`). The Profile tab's row opens the same dialog, as [profile_option_clicked](profile_option_clicked.md) with `option=get_mobile_app`.
- Related: [mobile_app_callout_dismissed](mobile_app_callout_dismissed.md), [mobile_app_store_clicked](mobile_app_store_clicked.md).
- Only the web and the Mac fire it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 from the web until it has an analytics service.
