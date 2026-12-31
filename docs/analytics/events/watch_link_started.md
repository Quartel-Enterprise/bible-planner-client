# watch_link_started

**Tier:** P1 | **Domain:** Account

Captures the user starting to connect the watch, on the watch itself: the top of the funnel that ends in a connected watch.

## When it fires

The user taps Connect, Connect again, Use a code, New code or Try again on the watch.

## Trigger source

`core/watch/.../presentation/connect/WatchConnectPresenter.kt` — `WatchConnectUiEvent.OnConnectClick`, `OnUseCodeClick` and `OnRetryClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `method` | string | `paired_phone` | `paired_phone` (the phone in reach approves it) \| `code` (the person types the code in Profile › Connect watch) |

## Notes

- Every attempt logs one, so a user who retries logs several.
- Try again after a failed test sign-in (a debug build's test accounts on Connect) repeats that sign-in and logs none.
- Related: [watch_link_finished](watch_link_finished.md), [watch_link_dismissed](watch_link_dismissed.md). The phone's side of it is [watch_connected](watch_connected.md).
