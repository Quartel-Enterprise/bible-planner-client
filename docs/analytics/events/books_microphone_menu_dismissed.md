# books_microphone_menu_dismissed

**Tier:** P2 | **Domain:** Books

Captures the microphone picker of the voice search closing.

## When it fires

The "Microphone" menu closes, with or without a pick.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnMicrophoneMenuDismiss`

## Parameters

None.

## Notes

- Web only, as [books_microphone_menu_opened](books_microphone_menu_opened.md).
