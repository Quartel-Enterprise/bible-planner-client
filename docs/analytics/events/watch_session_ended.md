# watch_session_ended

**Tier:** P1 | **Domain:** Account

Captures a watch losing its account and erasing its data. Volume beyond what sign-outs explain means watches are losing sessions they should keep.

## When it fires

The watch finds its session over, wherever it was ended: signed out on the phone, from Connected devices, or the account deleted.

## Trigger source

`core/watch/.../domain/usecase/KeepWatchAccountUseCase.kt` — the account is gone while the watch was connected, after the data is erased

## Parameters

None.

## Notes

- The watch has no sign-out of its own.
- A session that ended with the app closed is logged when it next starts.
- Related: [session_lost](session_lost.md), the phone's.
