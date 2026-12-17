# bible_version_downloaded_filter_toggled

**Tier:** P2 | **Domain:** BibleVersions

Captures the person showing only the Bible versions already on the device, or every version again.

## When it fires

The person toggles "Downloaded" in the Bible versions screen's filter menu.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnDownloadedFilterToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_active` | string | `"true"` | Whether only downloaded versions show after the toggle. The UiEvent carries no state; the ViewModel reads it from its filters |

## Notes

- Related: [bible_version_language_filter_changed](bible_version_language_filter_changed.md).
