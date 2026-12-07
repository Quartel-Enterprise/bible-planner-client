# books_microphone_denied_dismissed

**Tier:** P2 | **Domain:** Books

Captures the user closing the "Microphone blocked" dialog without going to the settings.

## When it fires

The user taps "Not now" (or "OK" on the web), or dismisses the dialog.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnMicrophoneDeniedDismiss`

## Parameters

None.

## Notes

- Related: [books_microphone_settings_opened](books_microphone_settings_opened.md), [books_voice_search_failed](books_voice_search_failed.md).
