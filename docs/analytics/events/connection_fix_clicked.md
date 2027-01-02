# connection_fix_clicked

**Tier:** P2 | **Domain:** Connection

Captures the person going to where the problem is solved: the Wi-Fi settings, the date and time settings or the network's sign-in page.

## When it fires

The filled button of the page about the connection, when its cause has somewhere to go.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionTroubleViewModel.kt` — `ConnectionTroubleUiEvent.OnFixClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `server` | The cause shown: `server` \| `offline` \| `no_answer` (nobody answered and the network looks fine) \| `slow_network` \| `captive_portal` (Android) \| `wrong_clock` (not on the web) \| `none` |

## Notes

- Android opens all three. The Mac opens the Wi-Fi and the date and time settings. The iPhone and the iPad open none, so the text tells the way, and the web has no such button.
- The same button on a failed screen logs nothing.
