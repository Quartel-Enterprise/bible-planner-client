# book_finale_replayed

**Tier:** P2 | **Domain:** Books

Captures the person asking to see a book's finale again.

## When it fires

The person taps the wide cover of a book whose finale was already seen, on the book's page or still in the sheet. A tap before that does nothing and sends nothing.

## Trigger source

- `feature/book_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookdetails/presentation/viewmodel/BookDetailsViewModel.kt` — `BookDetailsUiEvent.OnCoverClick`
- `feature/book_finale/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookfinale/presentation/viewmodel/BookFinaleViewModel.kt` — `BookFinaleUiEvent.OnCoverClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `rut` | Standard param; the book that was finished |
| `surface` | string | `sheet` | Where it plays: `sheet` (over the reader, a day or the plan) \| `page` (in the cover of the book's own page) |

## Notes

- Related: [book_finale_shown](book_finale_shown.md), which only counts the first showing.
