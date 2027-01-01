# books_voice_search_started

**Tier:** P2 | **Domain:** Books

Captures the user starting a voice search on the Books tab. Compared with [books_search_used](books_search_used.md), it shows how many searches are spoken rather than typed.

## When it fires

The user taps the microphone of the Books search: inside the search field on Android, iOS and the web (only in browsers that recognize speech), and beside the Books menus on the Mac. On iOS and the Mac it shows only while the search is empty.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnVoiceSearchClick`

## Parameters

None.

## Notes

- The microphone permission prompt, if the system shows one, comes after this event.
- Related: [books_voice_search_started](books_voice_search_started.md), [books_voice_search_recognized](books_voice_search_recognized.md), [books_voice_search_failed](books_voice_search_failed.md).
