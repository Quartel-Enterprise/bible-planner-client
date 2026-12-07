# rate_app_store_dismissed

**Tier:** P3 | **Domain:** Settings

A web user closed the "Rate the app" dialog without picking a store.

## When it fires

User cancels the dialog, presses Escape or clicks outside it.

## Trigger source

`feature/profile/src/commonMain/kotlin/com/quare/bibleplanner/feature/profile/presentation/viewmodel/ProfileViewModel.kt` — `ProfileUiEvent.OnRatingStoreChooserDismiss`

## Parameters

None.

## Notes

- Only the web fires it, and the web binds `SilentAnalyticsService` (see [Architecture](../README.md#architecture)): nothing reaches GA4 until the web has an analytics service. Once it does, compare with [rate_app_store_clicked](rate_app_store_clicked.md) for the share of users who go on to a store.
