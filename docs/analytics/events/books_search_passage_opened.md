# books_search_passage_opened

**Tier:** P2 | **Domain:** Books

Captures the user opening a passage that the Books search found by reference ("Gênesis 3,4", "jo 3", "1 Co 13:4-7"). It tells how often people search for a passage rather than a book, and whether they look for whole chapters or verses.

## When it fires

The Books search text reads as a Bible reference, so a "Go to" group lists the passages it can mean above the books. The user taps one of them, or presses Enter (the keyboard's search key) in the search field, which opens the first one. The reader opens at the chapter and, when the reference has verses, scrolls to them and highlights them.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnPassageClick(passage: BookPassageModel)` and `BooksUiEvent.OnSearchSubmit`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `jhn` | The passage's book |
| `has_verse` | string | `"true"` | The reference names a verse or a verse range, not only a chapter |
| `source` | string | `passage_row` | `passage_row` when a row was tapped, `keyboard` when Enter opened the first passage |

## Notes

- Enter with a search text that isn't a reference opens nothing and logs nothing.
- Compare with [books_search_used](books_search_used.md) with `is_reference = "true"` for how many reference searches end in an opened passage.
- Related: [book_clicked](book_clicked.md).
