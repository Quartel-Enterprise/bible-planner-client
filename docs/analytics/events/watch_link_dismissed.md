# watch_link_dismissed

**Tier:** P2 | **Domain:** Account

Captures the user leaving the connect flow on the watch, back to its first screen.

## When it fires

The user swipes away any screen of the flow after the first.

## Trigger source

`core/watch/.../presentation/connect/WatchConnectPresenter.kt` — `WatchConnectUiEvent.OnBack`

## Parameters

None.

## Notes

- It also fires on a screen that explains a failure, after its [watch_link_finished](watch_link_finished.md).
- Not after a test sign-in (a debug build's test accounts on Connect), which is no watch link.
