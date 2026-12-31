# books_layout_changed

**Tier:** P2 | **Domain:** Books

Captures the user switching the Books tab between the list and the grid densities. Layout preference distribution decides which presentation deserves design attention and which default to ship.

## When it fires

User picks an option of the layout selector on the Books tab, or changes the grid's density with a pinch (Android, iPhone and iPad) or with ⌘+ / ⌘− (Mac). A pinch or shortcut that changes nothing (on the list, or past the first or last density) is not tracked.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnLayoutFormatSelect(layoutFormat: BookLayoutFormat)` and `BooksUiEvent.OnGridZoom(zoom: BookGridZoom, source: BookGridZoomSource)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `layout` | string | `grid_medium` | The `BookLayoutFormat` now shown: `list` \| `grid` \| `grid_medium` \| `grid_dense` (the grids go from the largest cards to the smallest) |
| `source` | string | `pinch` | What changed it: `selector` \| `pinch` \| `keyboard` |

## Notes

- The columns behind each grid value depend on the screen's width: `grid`, `grid_medium` and `grid_dense` are 2, 3 and 4 columns on a phone. On Android, with a font scale above 1.3, a grid shows only the columns that stay wide enough for the text (2 on a phone), so there two grids may differ only in the size of their cards.
- Whoever never picked a layout sees `grid_medium`, which fires nothing. The default was `list` before, so a `list` event now means leaving the grid.
- Related: [books_sort_changed](books_sort_changed.md), [testament_switched](testament_switched.md).
