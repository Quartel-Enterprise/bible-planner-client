# books_voice_search_retried

**Tier:** P2 | **Domain:** Books

Captures the user trying the voice search again after it didn't catch what was said.

## When it fires

The user taps "Try again" on the voice search sheet showing "Didn't catch that".

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnVoiceSearchRetry`

## Parameters

None.

## Notes

- Related: [books_voice_search_started](books_voice_search_started.md), [books_voice_search_recognized](books_voice_search_recognized.md), [books_voice_search_failed](books_voice_search_failed.md).
