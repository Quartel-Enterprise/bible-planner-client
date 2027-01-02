# profile_option_clicked

**Tier:** P1 | **Domain:** Settings

Captures which entry the user taps in the Profile tab, the app's settings and utilities hub. It reveals which secondary features (donation, release notes, support, etc.) actually get discovered and used, and feeds the entry step of several funnels (monetization via `donate`, support via `contact_support`).

## When it fires

User taps any list item on the Profile screen.

## Trigger source

`feature/profile/src/commonMain/kotlin/com/quare/bibleplanner/feature/profile/presentation/viewmodel/ProfileViewModel.kt` — `ProfileUiEvent.OnItemClick(type: ProfileOptionItemType)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `release_notes` | `ProfileOptionItemType` value lowercased to snake_case: `become_pro`, `theme`, `app_language`, `instagram`, `privacy_policy`, `privacy_options`, `terms`, `donate`, `delete_progress`, `delete_account`, `edit_plan_start_day`, `reading_reminder`, `release_notes`, `bible_version`, `contact_support`, `rate_app`, `check_for_update`, `annotations`, `get_mobile_app`, `connect_watch`, `connection` (the row that only shows during an outage) |

## Notes

- The Pro banner card, login and logout rows are separate events on `ProfileUiEvent` (`OnProCardClick`, `OnLoginClick`, `OnLogoutClick`) and are covered by the monetization/auth funnels, not by this event.
- The enum value is `EDIT_PLAN_START_DAY` (day, not date), so the param value is `edit_plan_start_day`.
- Destination impressions are also captured by [screen_view](screen_view.md); this event additionally covers options that open external links (`instagram`, `rate_app`) with no screen of their own. `privacy_policy` and `terms` open the `legal_document` screen in the apps, and the site's page on the web.
- Versions before the Web App row's removal could also send `option=web_app` (the Profile Web App row, hidden by the `profile_web_app_enabled` Remote Config flag); current versions never do.
- `rate_app` opens the place where the person writes the review (`GetAppReviewLinkUseCase`): the App Store's review form on iOS and macOS, the Microsoft Store's on Windows, and the Google Play listing on Android, which has no link to its form. There this tap is the only event for that action, and no store tells whether a review was sent. Versions before the review link opened the App Store listing on iOS and the website on macOS. The Windows app only has the row after 2.17.0. On the web it opens a dialog that asks which store, followed by [rate_app_store_clicked](rate_app_store_clicked.md) or [rate_app_store_dismissed](rate_app_store_dismissed.md).
- Every tap is logged, including a repeat the ViewModel ignores: a second tap on a link row within one second, on `privacy_options` while the consent form is open, or on `delete_progress` while the progress is still being read. Count distinct opens per session rather than raw events for those options.
- `connect_watch` is a row of signed-in users only: it opens the sheet that connects a watch, followed by [watch_connect_submitted](watch_connect_submitted.md) or [watch_connect_dismissed](watch_connect_dismissed.md).
- `get_mobile_app` is a row of the web and the Mac only: it opens the dialog to get the phone app, followed by [mobile_app_store_clicked](mobile_app_store_clicked.md) or [mobile_app_dismissed](mobile_app_dismissed.md).
