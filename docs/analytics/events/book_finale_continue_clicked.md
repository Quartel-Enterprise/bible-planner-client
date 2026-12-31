# book_finale_continue_clicked

**Tier:** P2 | **Domain:** Books

Captures the person going on from the sheet of a book they just finished.

## When it fires

User taps "Continue" in the finale's sheet.

## Trigger source

`feature/book_finale/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookfinale/presentation/viewmodel/BookFinaleViewModel.kt` — `BookFinaleUiEvent.OnContinueClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- The book is in the `screen_view` of the sheet (`book_finale`), and whether the finale had ended in [book_finale_ended](book_finale_ended.md).
- Related: [book_finale_dismissed](book_finale_dismissed.md).
