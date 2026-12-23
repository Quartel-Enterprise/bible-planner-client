# bible_version_selected

**Tier:** P1 | **Domain:** BibleVersions

Captures the user switching the active Bible version. Version popularity guides which translations to prioritize, license and pre-bundle.

## When it fires

The user taps a downloaded version in the Bible version selector, making it the active reading version.

## Trigger source

`feature/preferences/bible_version/.../presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnSelect(id)` → `SetSelectedVersionUseCase`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `version_id` | string | `nvi` | Bible version identifier |

## Notes

- Only downloaded versions are selectable; selecting is independent of downloading ([bible_version_download_started](bible_version_download_started.md)).
- Selector impressions are covered by [screen_view](screen_view.md) (`screen_name=bible_version_selector`).
- Re-selecting the already-active version is not logged, except when the account holds another version (picked on another device and not used here yet): picking the current one then keeps it for the whole account.
- A version that arrives from another device by sync is not logged; the device where it was picked logs it.
