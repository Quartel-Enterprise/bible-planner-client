# update_prompt_shown

**Tier:** P1 | **Domain:** Updates

Captures an update prompt being shown to the user because a newer app version is available. It is the entry step of the in-app update funnel and, via `source`, separates the passive auto-prompt from an explicit manual check.

## When it fires

An update was detected — either automatically when the app is opened or brought back to the foreground (when a prompt is due, see [Notes](#notes)), or after the user manually taps "Buscar atualizações" on the Profile screen. What is shown depends on the platform: Android launches the Google Play flexible update flow directly, while iOS presents the in-app "Atualização disponível" sheet and Windows a dialog (`InAppUpdateNavRoute`).

## Trigger source

- Android: `core/in_app_update/src/commonMain/kotlin/com/quare/bibleplanner/core/inappupdate/domain/usecase/impl/ShowUpdatePromptUseCase.kt`, right before starting the Play update flow.
- iOS and Windows: `feature/in_app_update/src/commonMain/kotlin/com/quare/bibleplanner/feature/inappupdate/presentation/InAppUpdateViewModel.kt` — `init` block.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `startup` | Where the prompt came from: `startup` (background check on app launch or on return from background) \| `manual` (user tapped "Buscar atualizações") |
| `version` | string | `2.0.0` | Available version. Present on iOS (from the App Store lookup); **omitted on Android**, where Google Play exposes only a version code, not a name, and on Windows when the Microsoft Store doesn't tell a version above the one running |

## Notes

- A manual check that finds **no** update produces only [profile_option_clicked](profile_option_clicked.md) with `option=check_for_update` and no `update_prompt_shown` — so "manual checks that found an update" = manual `update_prompt_shown`, and "manual checks with no update" = the difference.
- On iOS and Windows the impression is also captured generically by [screen_view](screen_view.md) with `screen_name=in_app_update`; this event adds the `source`/`version` funnel context that `screen_view` deliberately omits. Android has no sheet, so it fires this event with no matching `screen_view`.
- The automatic prompt follows the pending version: once when the version is first seen, again 3 days later, then every 7 days while it stays pending. A newer version starts over. The time of the last prompt, the version it was for and how many prompts that version had are persisted in DataStore (`update_prompt_last_prompted_at`, `update_prompt_version_id`, `update_prompt_version_prompt_count`), so this survives the app being killed. The version is its name on iOS and Windows (on Windows, the one running when the Microsoft Store doesn't tell the new one) and its version code on Android.
- The app asks the store at most once an hour in each run, so a prompt that becomes due can come up to an hour late. A check that fails, or whose answer finds the app already in the background, prompts nothing and is made again on the next return.
- A `manual` check always prompts, and counts as a prompt of that version: the next `startup` one waits from it.
- **The cadence changed after 2.17.0.** Up to 2.17.0 the automatic prompt came back every hour the app was opened. Filter by `app_version` when comparing impressions per user.
- On Android, an update that was already downloaded but not installed yet does **not** fire this event: it installs once the person leaves the app, or right away on a manual check, firing [update_install_started](update_install_started.md).
- Windows fires it only after 2.17.0. The Mac never does (the checker is a no-op and the row is hidden).
