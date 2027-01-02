# sync_failed

**Tier:** P2 | **Domain:** Auth

Captures a failed snapshot pull: a logged-in, connected user did not receive (part of) their remote data. This is the sync pipeline's error rate; spikes point at backend or schema regressions that would otherwise surface only as vague "my progress disappeared" support tickets.

## When it fires

A `Synchronizer`'s snapshot fetch or apply throws during one of the `SyncCoordinator`'s pulls: on each realtime `CONNECTED`, or right after a sign-in, or during a one-shot sync (`SyncOnce`). A pull the Supabase client drops its session from is cancelled and sends nothing; only one whose fetches ended right before the cancellation sends it, since those snapshots may have come back empty and are not applied. `SyncCoordinator` starts that pull over once the session is back, so it can send `sync_failed` and then `sync_completed`. One event per try of a pull, however many datasets failed.

## Trigger source

`core/sync/.../SnapshotPuller.kt` — `fetchAndApplyAll()`, when any fetch or apply fails, called from `SyncCoordinator`'s `SessionPuller.pull()` and from `SyncOnceUseCase` (not a ViewModel; background pipeline)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Failures are caught per synchronizer, so one connected-cycle can fail for one dataset while others succeed; a cycle with any failure counts as `sync_failed` (see [sync_completed](sync_completed.md)). If dataset-level detail proves necessary, add a param during implementation rather than new events.
- The failure is already reported to Crashlytics as a non-fatal via `Logger.e`; this event exists for rate monitoring in GA4, not for stack traces.
- Silent to the user — there is no error UI on this path, so analytics is the only product-side visibility.
