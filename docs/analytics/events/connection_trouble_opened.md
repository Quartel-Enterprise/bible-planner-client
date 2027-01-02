# connection_trouble_opened

**Tier:** P2 | **Domain:** Connection

Captures the person asking what is happening from the notice of an outage.

## When it fires

Learn more on the notice.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionNoticeViewModel.kt` — `ConnectionNoticeUiEvent.OnUnderstandClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `server` | The cause shown: `server` \| `offline` \| `no_answer` (nobody answered and the network looks fine) \| `slow_network` \| `captive_portal` (Android) \| `wrong_clock` (not on the web) |

## Notes

- The same page opened from a failed screen is only covered by [screen_view](screen_view.md) (`connection_trouble`).
- Funnel: [connection_trouble_shown](connection_trouble_shown.md) → `connection_trouble_opened` → [connection_retry_clicked](connection_retry_clicked.md).
