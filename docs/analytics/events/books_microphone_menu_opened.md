# books_microphone_menu_opened

**Tier:** P2 | **Domain:** Books

Captures the person opening the microphone picker of the voice search.

## When it fires

The user opens the "Microphone" menu on the voice search sheet.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnMicrophoneMenuOpen`

## Parameters

None.

## Notes

- Web only: SwiftUI's `Picker` doesn't report opening or closing, so the Mac never sends it.
- Related: [books_microphone_selected](books_microphone_selected.md), [books_microphone_menu_dismissed](books_microphone_menu_dismissed.md).
