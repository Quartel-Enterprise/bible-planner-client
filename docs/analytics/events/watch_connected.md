# watch_connected

**Tier:** P1 | **Domain:** Account

Captures a watch joining the user's account through a code typed on another device.

## When it fires

The server accepts the code sent from Profile › Connect watch.

## Trigger source

`feature/connect_watch/.../presentation/viewmodel/ConnectWatchViewModel.kt` — success of `ConnectWatchUiEvent.OnConnectClick`

## Parameters

None. The watch's name is user content and is intentionally not sent.

## Notes

- It is logged by the device that approved the code. The watch gets its own session a few seconds later, on its next poll.
- Related: [watch_connect_submitted](watch_connect_submitted.md), [watch_connect_failed](watch_connect_failed.md).
