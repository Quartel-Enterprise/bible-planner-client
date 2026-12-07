# books_microphone_settings_opened

**Tier:** P2 | **Domain:** Books

Captures the user going to the system settings to allow the microphone after the voice search was denied it.

## When it fires

The user taps "Open settings" on the "Microphone blocked" dialog (Android, iOS and the Mac; the web's dialog has no settings page to open).

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BooksViewModel.kt` — `BooksUiEvent.OnMicrophoneSettingsClick`

## Parameters

None.

## Notes

- Related: [books_microphone_denied_dismissed](books_microphone_denied_dismissed.md), [books_voice_search_failed](books_voice_search_failed.md).
