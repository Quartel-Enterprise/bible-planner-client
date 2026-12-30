# update_install_started

**Tier:** P2 | **Domain:** Updates

Captures the app installing a downloaded update (Android only). It closes the flexible-update funnel: every successful download is meant to end here, though it can take a while, since the install waits for the person to leave the app.

## When it fires

Right before Play Core's `completeUpdate()` is called, which installs the update. Three moments lead there:

- The app goes to the background with an update already downloaded, in this run of the app or in an earlier one. Play installs it silently.
- The download finishes while the app is already in the background. Play installs it silently too.
- The user taps "Buscar atualizações" and there is an update already downloaded. The app restarts in front of them, since they asked for it.

The first two don't happen while a chapter's voice or an episode plays (or waits for a call to end), while an AI study is being generated, while a screen the app opened over itself, such as a rewarded ad or another app's page, is still up, nor when the person only locked the phone. The install then waits for the next time the app goes to the background.

## Trigger source

`core/in_app_update/src/commonMain/kotlin/com/quare/bibleplanner/core/inappupdate/domain/usecase/impl/InstallDownloadedUpdateUseCase.kt`, called from `InstallUpdateInBackgroundUseCase` (in the background) and `ShowUpdatePromptUseCase` (manual check).

## Parameters

_None._

## Notes

- **Android only**: iOS updates go through the App Store, and desktop has no updater.
- **Meaning changed in 2.14.0.** Up to 2.13.0 it fired only when the user tapped "Reiniciar agora" on the "Atualização baixada" sheet; from 2.14.0 to 2.17.0 the sheet is gone and it fired as soon as the download ended, restarting the app; after 2.17.0 it fires when the app is in the background, or on a manual check. Filter by `app_version` when a funnel spans more than one of them.
- Versions up to 2.13.0 still send `update_install_postponed` (the user tapped "Mais tarde" or closed the sheet) and a [screen_view](screen_view.md) with `screen_name=update_downloaded` (the sheet opening). 2.14.0 and later never send either, so both are no longer in the catalog.
- It fires once per download in a process: if `completeUpdate()` doesn't go through and the install is retried later in the same session, the retry isn't logged again.
- This marks the install *start*; the actual version change is confirmed by the auto-collected `app_update` event on the next launch.
