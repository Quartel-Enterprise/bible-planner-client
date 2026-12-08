# episodes_search_used

**Tier:** P2 | **Domain:** Episodes

Captures the user searching for a series by its book's name on the Episodes tab. It shows whether the list of series is short enough to browse or people look a book up.

## When it fires

User types in the Episodes search field. `OnSearchQueryChange` fires on every keystroke, so the ViewModel debounces it: it logs once the typing stops for a second, with a non-empty query.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnSearchQueryChange(query: String)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `query_length` | int | `4` | Character count of the debounced query. The query text itself is never logged |

## Notes

- The search is accent-insensitive and tolerates typos, as the Books tab's does.
- Clearing the field is a separate event: [episodes_search_cleared](episodes_search_cleared.md).
- Related: [books_search_used](books_search_used.md).
