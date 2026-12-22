# mobile_app_callout_dismissed

**Tier:** P2 | **Domain:** Settings

How often the sidebar's callout to get the phone app is turned away, against how often it is clicked.

## When it fires

User clicks the X of the callout at the end of the sidebar, on the web's desktop layout or on the Mac. The callout then stays hidden on that device.

## Trigger source

`feature/main/src/commonMain/kotlin/com/quare/bibleplanner/feature/main/presentation/viewmodel/MainScreenViewModel.kt` — `MainScreenUiEvent.MobileAppCalloutDismissed`

## Parameters

None.

## Notes

- Fires at most once per device: the callout doesn't come back, and the Profile tab's row keeps opening the dialog.
- Related: [mobile_app_callout_clicked](mobile_app_callout_clicked.md).
- Only the web and the Mac fire it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 from the web until it has an analytics service.
