# bible_version_selected

**Tier:** P1 | **Domain:** BibleVersions

Captures the user switching the active Bible version. Version popularity guides which translations to prioritize, license and pre-bundle.

## When it fires

The user taps a version in the Bible version selector, or in the watch's list of versions, making it the active reading version, or reads a chapter the selected version is missing in another one already downloaded.

## Trigger source

`feature/preferences/bible_version/.../presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnSelect(id)` → `SetSelectedVersionUseCase`

`core/watch/.../presentation/version/WatchBibleVersionPresenter.kt` — `WatchBibleVersionUiEvent.OnVersionClick(versionId)` (`source=watch_bible_version`)

`feature/read/.../presentation/download/ReadVersionDownloader.kt` — `ReadUiEvent.OnReadInDownloadedVersionClick` (`source=reader`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `version_id` | string | `nvi` | Bible version identifier |
| `source` | string | `watch_bible_version` | `watch_bible_version` on the watch, `reader` from a missing chapter's "Read in a downloaded version"; absent in the selector |

## Notes

- Outside the watch, only downloaded versions are selectable; the watch downloads chapters, so it offers them all. Selecting is independent of downloading ([bible_version_download_started](bible_version_download_started.md)).
- Selector impressions are covered by [screen_view](screen_view.md) (`screen_name=bible_version_selector`).
- Re-selecting the already-active version is not logged, except when the account holds another version (picked on another device and not used here yet): picking the current one then keeps it for the whole account.
- With "Sync across devices" off ([setting_sync_toggled](setting_sync_toggled.md), `setting=bible_version`) the pick stays on the device, and is logged the same way.
- A version that arrives from another device by sync is not logged; the device where it was picked logs it.
