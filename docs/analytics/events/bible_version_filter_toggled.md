# bible_version_filter_toggled

**Tier:** P2 | **Domain:** BibleVersions

Captures the person turning one of the Bible versions screen's filters on or off: the versions downloaded to the
device, or one language. Shows whether people narrow the growing list, and to which language.

## When it fires

The person taps an option in the Bible versions filter menu. The languages exclude each other, so turning one on
turns the language picked before off without an event of its own.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnToggleFilter(filterType: BibleVersionFilterType)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `filter_type` | string | `language` | The toggled filter: `downloaded` \| `language` |
| `language` | string | `pt-BR` | The language's locale tag (`en`, `pt-BR`, `es`); only sent when `filter_type` is `language` |
| `is_active` | string | `"true"` | The filter's state after the toggle |

## Notes

- Related: [bible_version_search_used](bible_version_search_used.md), [bible_version_filters_cleared](bible_version_filters_cleared.md).
