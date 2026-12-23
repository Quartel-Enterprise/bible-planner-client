# watch_connect_dismissed

**Tier:** P2 | **Domain:** Account

Captures the user leaving Profile › Connect watch without connecting one, the drop-off of that funnel.

## When it fires

User closes the sheet (swipe, scrim tap, close button, Escape or system back) before a watch is connected.

## Trigger source

`feature/connect_watch/.../presentation/viewmodel/ConnectWatchViewModel.kt` — `ConnectWatchUiEvent.OnDismiss`

## Parameters

None.

## Notes

- The sheet closes by itself once the watch is connected, which logs [watch_connected](watch_connected.md) and not this event.
- Closing it while the code is being sent logs this event, though the server may still accept the code and connect the watch.
