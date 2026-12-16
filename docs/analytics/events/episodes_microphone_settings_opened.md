# episodes_microphone_settings_opened

**Tier:** P2 | **Domain:** Episodes

Captures the user going to the system settings to allow the microphone after the voice search was denied it.

## When it fires

The user taps "Open settings" on the "Microphone blocked" dialog (Android, iOS and the Mac; the web's dialog has no settings page to open).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnMicrophoneSettingsClick`

## Parameters

None.

## Notes

- Related: [episodes_microphone_denied_dismissed](episodes_microphone_denied_dismissed.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_microphone_settings_opened](books_microphone_settings_opened.md).
