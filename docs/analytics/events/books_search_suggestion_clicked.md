# books_search_suggestion_clicked

**Tier:** P2 | **Domain:** Books

Captures the user tapping one of the "Did you mean:" names under a corrected book search. It tells whether the closest name the search picked on its own was the wrong one, and how often.

## When it fires

The Books search found nothing matching the typed text, showed the closest book name instead, and listed other names just as close as "Did you mean:" buttons. The user taps one, which replaces the search text with that name.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnSearchSuggestionClick(suggestion: SearchSuggestionModel<BookId>)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `job` | The book whose name was tapped |

## Notes

- A high rate relative to [books_search_used](books_search_used.md) with `is_corrected = "true"` means the search ranks the wrong name first.
- Related: [books_search_cleared](books_search_cleared.md).
