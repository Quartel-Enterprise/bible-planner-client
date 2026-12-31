# cover_passage_opened

**Tier:** P2 | **Domain:** Books

Captures the user opening one of the passages a book's cover was inspired by. Shows whether the covers lead people into the text, and which passages do.

## When it fires

User taps a reference in the line under the wide cover on the book-details screen ("Inspired by Ruth 3:15–17 and 4:17–22", where each reference is a link of its own). The reader opens at the passage's chapter, scrolls to its verses and highlights them.

## Trigger source

`feature/book_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookdetails/presentation/viewmodel/BookDetailsViewModel.kt` — `BookDetailsUiEvent.OnCoverPassageClick(reference)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `rut` | Standard param; the book whose cover it is |
| `reference` | string | `3:15–17` | The passage's chapter and verses, as the line writes them, with an en dash |

## Notes

- Each UI sends it from when it draws the wide cover ([#1303](https://github.com/Quartel-Enterprise/bible-planner-client/issues/1303)). For now, the Windows app does.
- The line is only there while the covers are on (`book_covers_enabled` in Remote Config).
- The passage behind the finale joins the line once the finale was seen. One that touches the first passage joins it into a single reference, so the same book can report two different ones.
- Related: [chapter_clicked](chapter_clicked.md), [screen_view](screen_view.md) (`read` with `book_id` and `chapter_number`).
