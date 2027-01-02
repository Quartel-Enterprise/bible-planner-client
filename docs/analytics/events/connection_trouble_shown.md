# connection_trouble_shown

**Tier:** P1 | **Domain:** Connection

Captures an outage reaching the person: the one-line notice at the bottom of the app. It measures how many people an outage touches, and whether it was our server or their connection.

## When it fires

Several requests in a row fail over at least 10 seconds with no answer between them, and the notice is shown. Once per outage: a new one only comes after everything worked again.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionNoticeViewModel.kt` — the trouble told by `ObserveConnectionTrouble`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `server` | The cause shown: `server` \| `offline` \| `no_answer` (nobody answered and the network looks fine) \| `slow_network` \| `captive_portal` (Android) \| `wrong_clock` (not on the web) |

## Notes

- Being offline shows no notice, since the device already says so, so `offline` never comes here.
- It is logged even when the screen on top already tells the failure and hides the notice.
- An event logged during an outage reaches GA4 as usual: it does not go through our server.
- Related: [connection_trouble_opened](connection_trouble_opened.md).
