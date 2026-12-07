# books_voice_search_cancelled

**Tier:** P2 | **Domain:** Books

Captures the user giving up on a voice search.

## When it fires

The user closes the voice search sheet with Cancel, or by dismissing it (swipe down, Escape, a tap outside), while it listens or after it didn't understand.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnVoiceSearchCancel`

## Parameters

None.

## Notes

- Not sent for a cancel that arrives after the sheet already closed, nor when the platform loses its recognizer (the screen was recreated mid-session): that one is `OnVoiceSearchInterrupted`, not tracked.
- Related: [books_voice_search_started](books_voice_search_started.md), [books_voice_search_recognized](books_voice_search_recognized.md), [books_voice_search_failed](books_voice_search_failed.md).
