# update_dismissed

**Tier:** P2 | **Domain:** Updates

Captures the user declining the "Atualização disponível" sheet. It is the drop-off counterpart to [update_accepted](update_accepted.md) and, split by `source`, shows whether the startup auto-prompt is perceived as intrusive.

## When it fires

The user dismisses the update sheet without updating — tapping "Agora não" or the close control, or answers "Agora não" (or Escape) in the Windows dialog. **iOS and Windows only** — Android never shows the sheet, so declining happens inside Google Play's own dialog and is not observable.

## Trigger source

`feature/in_app_update/src/commonMain/kotlin/com/quare/bibleplanner/feature/inappupdate/presentation/InAppUpdateViewModel.kt` — `InAppUpdateUiEvent.OnDismiss`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `startup` | Where the prompt came from: `startup` \| `manual` (propagated from `InAppUpdateNavRoute`) |

## Notes

- Both the "Agora não" button and the sheet's close/scrim dismissal route through the same `OnDismiss` event, so they are not distinguished.
- Dismissing does not disable future prompts permanently — the automatic prompt comes back 3 days after the first one and then every 7 days while the same version is pending, and right away for a newer version, so the same user can produce a `startup` `update_dismissed` again on each of those. Up to 2.17.0 it came back an hour later, so expect fewer dismissals per user from the next version on: filter by `app_version` when comparing.
