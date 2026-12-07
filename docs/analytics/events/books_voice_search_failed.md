# books_voice_search_failed

**Tier:** P2 | **Domain:** Books

Captures a voice search that ended without a usable result, and why.

## When it fires

The voice search is listening and the recognizer reports an error, an empty result, or the microphone or speech recognition permission is denied.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnVoiceSearchFailure(failure: BookVoiceSearchFailure) and BooksUiEvent.OnVoiceSearchResult with an empty transcript`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `not_understood` \| `microphone_denied` \| `unavailable` | `not_understood`: nothing usable was heard (silence, noise, a lost connection); `microphone_denied`: the person or the system refused the microphone or speech recognition; `unavailable`: the device or browser can't recognize speech |

## Notes

- `not_understood` shows "Didn't catch that" with Try again; `microphone_denied` shows the "Microphone blocked" dialog; `unavailable` just closes the sheet.
- Related: [books_voice_search_started](books_voice_search_started.md), [books_voice_search_recognized](books_voice_search_recognized.md), [books_voice_search_failed](books_voice_search_failed.md).
