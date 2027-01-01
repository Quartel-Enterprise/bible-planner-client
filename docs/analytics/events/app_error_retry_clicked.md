# app_error_retry_clicked

**Tier:** P2 | **Domain:** Web

The person retried after the app failed to start or a screen threw.

## When it fires

Try again on the error screen.

## Trigger source

`web/src/app/RootErrorBoundary.tsx`

## Parameters

None.

## Notes

- The page reloads right after; gtag sends what is pending as the page hides. The error itself is in Crashlytics.
- Web only, logged by the page itself rather than a ViewModel (see [Web](../README.md#web)).
