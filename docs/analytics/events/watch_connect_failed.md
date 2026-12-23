# watch_connect_failed

**Tier:** P1 | **Domain:** Account

Captures a code that didn't connect the watch, and why, to tell people who mistype or let the code expire from a failure of the app or the server.

## When it fires

The server refuses the code sent from Profile › Connect watch, or the request doesn't get an answer.

## Trigger source

`feature/connect_watch/.../presentation/viewmodel/ConnectWatchViewModel.kt` — failure of `ConnectWatchUiEvent.OnConnectClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `invalid_code` | `invalid_code` (wrong, expired or already used; the server doesn't say which) \| `too_many_attempts` \| `account_without_email` (the watch's session is created from the account's email) \| `no_connection` \| `unavailable` (a server error or a timeout) |

## Notes

- The sheet stays open with the error under the code, so one user can log several before a [watch_connected](watch_connected.md).
- Related: [watch_connect_submitted](watch_connect_submitted.md).
