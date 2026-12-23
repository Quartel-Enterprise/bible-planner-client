# episodes_search_used

**Tier:** P2 | **Domain:** Episodes

Captures the user searching the Episodes tab, by a book's name or by a Bible reference ("genesis 3"). It shows whether the list of series is short enough to browse or people look a book up.

## When it fires

User types in the Episodes search field. `OnSearchQueryChange` fires on every keystroke, so the ViewModel debounces it: it logs once the typing stops for a second, with a non-empty query. The same text reported again (focus, recomposition) neither restarts the second nor logs twice. Clearing the field, tapping a suggestion or a spoken search before the second is up drops it.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnSearchQueryChange(query: String)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `query_length` | int | `4` | Character count of the debounced query. The query text itself is never logged |
| `is_corrected` | string | `"true"` | Nothing matched the query as typed, so the list shows the closest book name instead. Both this and `is_reference` are true for a reference whose book is misspelled ("gnesis 2") |
| `is_reference` | string | `"false"` | The query was a Bible reference, which lists the episodes covering its chapter or says the book doesn't have it |

## Notes

- The search is the Books tab's: accent-insensitive, tolerant of typos, and reads references such as "gn 3", which point at the episodes whose chapters include 3, whatever their number.
- Clearing the field is a separate event: [episodes_search_cleared](episodes_search_cleared.md).
- Related: [books_search_used](books_search_used.md).
