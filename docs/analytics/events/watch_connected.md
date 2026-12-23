# watch_connected

**Tier:** P1 | **Domain:** Account

Captures a watch joining the user's account, through a code typed on another device or approved by the phone it is paired with.

## When it fires

The server accepts the code, sent from Profile › Connect watch or by the paired phone on its own.

## Trigger source

- `feature/connect_watch/.../presentation/viewmodel/ConnectWatchViewModel.kt` — success of `ConnectWatchUiEvent.OnConnectClick`
- `androidApp/.../watch/WatchLinkListenerService.kt` and `shared/src/iosMain/.../watch/PairedAppleWatchListener.kt` — the paired watch's request, approved (`source=paired_phone`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `paired_phone` | Only when the paired phone approved it, with no code typed |

The watch's name is user content and is intentionally not sent.

## Notes

- It is logged by the device that approved the code. The watch gets its own session a few seconds later, on its next poll.
- Related: [watch_connect_submitted](watch_connect_submitted.md), [watch_connect_failed](watch_connect_failed.md).
