# update_download_failed

**Tier:** P2 | **Domain:** Updates

Captures the download of an update aborting with an error: Google Play's flexible one on Android, the Microsoft Store's on Windows. The failure rate against [update_accepted](update_accepted.md) surfaces how reliable the in-app update path is in the field.

## When it fires

The Play Core install-state listener reports `InstallStatus.FAILED` for an in-progress flexible update. A global snackbar informing the user is shown at the same time.

On Windows, the Microsoft Store ends the download with any state but completed or canceled (no network, little battery, a network that costs money), and a notice says so.

## Trigger source

- Android: `feature/in_app_update/src/commonMain/kotlin/com/quare/bibleplanner/feature/inappupdate/presentation/InAppUpdateDownloadViewModel.kt` — `UpdateDownloadState.Failed` branch (fed by `AndroidInAppUpdater`'s `InstallStateUpdatedListener`).
- Windows: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/store/StartStoreUpdate.kt`.

## Parameters

_None._

## Notes

- **Android and Windows only**, Windows after 2.17.0. iOS hands off to the App Store and never downloads in-app, and the Mac has no updater.
- A successful download instead produces [update_install_started](update_install_started.md), once the app is in the background on Android, and once its window is in view with nothing playing or being generated on Windows; there is no separate `update_download_completed` event because that one already marks the milestone.
- Play Core does not expose a typed failure reason here, so no `reason` parameter is logged.
- An install that fails after its download isn't logged on Windows: only a notice tells it. A download the person declined logs nothing.
