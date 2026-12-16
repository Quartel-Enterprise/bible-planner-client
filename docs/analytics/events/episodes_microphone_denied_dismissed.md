# episodes_microphone_denied_dismissed

**Tier:** P2 | **Domain:** Episodes

Captures the user closing the "Microphone blocked" dialog without going to the settings.

## When it fires

The user taps "Not now" (or "OK" on the web), or dismisses the dialog.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnMicrophoneDeniedDismiss`

## Parameters

None.

## Notes

- Related: [episodes_microphone_settings_opened](episodes_microphone_settings_opened.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_microphone_denied_dismissed](books_microphone_denied_dismissed.md).
