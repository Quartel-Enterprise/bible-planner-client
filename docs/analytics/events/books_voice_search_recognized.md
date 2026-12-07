# books_voice_search_recognized

**Tier:** P2 | **Domain:** Books

Captures a voice search that understood something, which becomes the Books search text.

## When it fires

The platform's speech recognizer returns a final, non-empty transcript while the voice search sheet is open. The sheet closes and the search shows the results; nothing opens by itself.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnVoiceSearchResult(transcript: String)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `query_length` | int | `7` | Character count of the recognized text. The text itself is never logged |
| `is_corrected` | string | `"true"` | Nothing matched the recognized text as heard, so the results are those of the closest book name |

## Notes

- An empty final transcript is reported as [books_voice_search_failed](books_voice_search_failed.md) with `reason` `not_understood` instead.
- A result that arrives after the user cancelled is ignored and not tracked.
- Related: [books_voice_search_started](books_voice_search_started.md), [books_voice_search_recognized](books_voice_search_recognized.md), [books_voice_search_failed](books_voice_search_failed.md).
