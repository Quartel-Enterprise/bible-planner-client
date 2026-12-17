# bible_version_filters_cleared

**Tier:** P2 | **Domain:** BibleVersions

Resetting the Bible versions screen's search and filters at once.

## When it fires

The person taps "Clear filters" on the screen's no-results state. It drops the search query, the language filter and
the downloaded filter.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnClearFiltersClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.
