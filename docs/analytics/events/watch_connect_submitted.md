# watch_connect_submitted

**Tier:** P1 | **Domain:** Account

Captures the user sending the code their watch shows, the middle step of the funnel that connects a watch: the row in Profile, the code sent, the watch connected.

## When it fires

User taps Connect (or submits from the keyboard) with the six characters typed, in Profile › Connect watch.

## Trigger source

`feature/connect_watch/.../presentation/viewmodel/ConnectWatchViewModel.kt` — `ConnectWatchUiEvent.OnConnectClick`

## Parameters

None. The code is a credential of the watch and is intentionally not sent.

## Notes

- A tap the ViewModel ignores (a code still incomplete, one already on its way, no internet) fires nothing.
- Every submission ends in [watch_connected](watch_connected.md) or [watch_connect_failed](watch_connect_failed.md), unless the sheet is closed before the answer.
- The sheet impression is covered by [screen_view](screen_view.md) (`screen_name=connect_watch`), and the row that opens it by [profile_option_clicked](profile_option_clicked.md) (`option=connect_watch`).
