# initial_sync_completed

**Tier:** P2 | **Domain:** Auth

Captures the end of the first sync after a sign-in: the pull that brings an account's existing data into a device that had none of it, while the app shows "Bringing your data…". Its duration says how long people wait for their progress after signing in on a new device, the slowness this indicator explains and the number to watch when making that pull faster.

## When it fires

The first snapshot pull after a sign-in (`SessionSource.SignIn`, or `External` for the web's OAuth redirect) to an existing account lands every dataset. Not for a brand-new account (created less than 10 seconds before the sign-in, as `IsNewAccountUseCase` reads it), a restored session or a refresh. If that pull fails (offline, a server error), it fires once a later pull of the same session succeeds, with the time counted from the first attempt.

## Trigger source

`core/sync/.../SyncCoordinator.kt` — `SessionPuller.pull()`, when the pending first sync completes (not a ViewModel; a session-scoped background pipeline driven by `ObserveSync`).

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `duration_ms` | Long | `3200` | Milliseconds from the start of the first pull to the moment every dataset landed. |

## Notes

- At most once per sign-in; a routine pull (app start, reconnection) never fires it. The pull itself still fires [sync_completed](sync_completed.md) or [sync_failed](sync_failed.md).
- Not fired when the user signs out or switches accounts before it completes.
- Related: [login](login.md) (the sign-in that starts it).
