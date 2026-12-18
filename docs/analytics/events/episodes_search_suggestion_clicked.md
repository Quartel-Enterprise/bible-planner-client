# episodes_search_suggestion_clicked

**Tier:** P2 | **Domain:** Episodes

Captures the user tapping one of the "Did you mean:" names under a corrected book search. It tells whether the closest name the search picked on its own was the wrong one, and how often.

## When it fires

The Episodes search found nothing matching the typed text, showed the closest book name instead, and listed other names just as close as "Did you mean:" buttons. The user taps one, which replaces the search text with that name.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnSearchSuggestionClick(suggestion: SearchSuggestionModel<BookId>)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `job` | The book whose name was tapped |

## Notes

- A high rate relative to [episodes_search_used](episodes_search_used.md) with `is_corrected = "true"` means the search ranks the wrong name first.
- Related: [episodes_search_cleared](episodes_search_cleared.md).
- The Books tab reports the same action as [books_search_suggestion_clicked](books_search_suggestion_clicked.md).
