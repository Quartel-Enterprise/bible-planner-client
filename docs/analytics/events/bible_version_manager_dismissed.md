# bible_version_manager_dismissed

**Tier:** P2 | **Domain:** BibleVersions

Captures the user closing the Bible versions screen. Shows how often it is opened and closed without further action.

## When it fires

The user closes the Bible versions: the back arrow of the page on a phone, the X, a tap outside or Escape on the
dialog of a wide window, or the web's breadcrumb back to the screen below.

Android's system back and the iPhone's edge swipe on the page pop the route without the event, as on the Day's page,
so the event undercounts leaving on phones.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnDismiss`

## Parameters

None.

## Notes

- Destination impression for the screen itself is covered by [screen_view](screen_view.md) (`bible_version_selector`, `screen`).
- Related: [bible_version_selected](bible_version_selected.md), [bible_version_manage_clicked](bible_version_manage_clicked.md).
