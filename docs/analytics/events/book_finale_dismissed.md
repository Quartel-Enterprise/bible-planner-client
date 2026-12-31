# book_finale_dismissed

**Tier:** P2 | **Domain:** Books

Captures the finale's sheet closed any other way than with its button.

## When it fires

User closes the sheet with the X, a swipe, a tap outside, Escape or the back gesture.

## Trigger source

`feature/book_finale/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookfinale/presentation/viewmodel/BookFinaleViewModel.kt` — `BookFinaleUiEvent.OnDismiss`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- A sheet that reports its own close after the button sends only [book_finale_continue_clicked](book_finale_continue_clicked.md).
- Related: [book_finale_continue_clicked](book_finale_continue_clicked.md), [book_finale_ended](book_finale_ended.md).
