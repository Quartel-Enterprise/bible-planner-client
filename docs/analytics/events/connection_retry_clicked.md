# connection_retry_clicked

**Tier:** P2 | **Domain:** Connection

Captures the person trying the connection again from the page that explains it.

## When it fires

Try again, or the small Try now, on the page about the connection.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionTroubleViewModel.kt` — `ConnectionTroubleUiEvent.OnRetryClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `server` | The cause shown: `server` \| `offline` \| `no_answer` (nobody answered and the network looks fine) \| `slow_network` \| `captive_portal` (Android) \| `wrong_clock` (not on the web) \| `none` |

## Notes

- The retry of a failed screen is that screen's own event.
- The app also tries by itself once the connection is back, with no event.
