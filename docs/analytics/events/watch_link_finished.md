# watch_link_finished

**Tier:** P1 | **Domain:** Account

Captures how an attempt to connect the watch ended, to tell which step of the flow people get stuck on.

## When it fires

The watch gets its session, or the attempt stops at a screen that explains why it didn't.

## Trigger source

`core/watch/.../presentation/connect/WatchConnectPresenter.kt` — end of the attempt started by [watch_link_started](watch_link_started.md)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `method` | string | `paired_phone` | `paired_phone` (the phone in reach approves it) \| `code` (the person types the code in Profile › Connect watch) |
| `result` | string | `connected` | `connected` \| `phone_signed_out` \| `phone_out_of_reach` \| `phone_app_missing` \| `code_expired` \| `account_without_email` \| `no_connection` \| `failed` |

## Notes

- An attempt left with a swipe logs [watch_link_dismissed](watch_link_dismissed.md) instead, unless it had already ended.
