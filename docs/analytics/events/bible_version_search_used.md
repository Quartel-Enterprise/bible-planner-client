# bible_version_search_used

**Tier:** P2 | **Domain:** BibleVersions

Captures the person searching the Bible versions screen by a version's name or abbreviation. It shows whether the
list grew long enough that people look a version up instead of scrolling, and how often a search finds nothing.

## When it fires

The person types in the "Search versions" field. `OnSearchQueryChange` fires on every keystroke and the list follows
each one, so the event is debounced: one second after the last keystroke, once per typing burst, with a non-empty
query. The same text reported again (focus, recomposition) neither restarts the second nor logs twice, and
clearing the filters or tapping a "Did you mean" suggestion before the second is up drops it.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnSearchQueryChange(query: String)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `query_length` | int | `3` | Character count of the query. The query text itself is never logged |
| `count` | int | `2` | How many versions the search and the active filters left on the screen; `0` is a search that found nothing |

## Notes

- Related: [bible_version_filter_toggled](bible_version_filter_toggled.md),
  [bible_version_filters_cleared](bible_version_filters_cleared.md).
