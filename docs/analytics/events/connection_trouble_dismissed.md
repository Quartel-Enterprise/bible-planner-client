# connection_trouble_dismissed

**Tier:** P2 | **Domain:** Connection

Captures the person closing the page about the connection.

## When it fires

Closing it: its button, a tap outside, a swipe down, Escape or the system back.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionTroubleViewModel.kt` — `ConnectionTroubleUiEvent.OnDismiss`

## Parameters

None.

## Notes

- Also when everything already worked again and the page said so.
- Destination impression is covered by [screen_view](screen_view.md) (`connection_trouble`).
