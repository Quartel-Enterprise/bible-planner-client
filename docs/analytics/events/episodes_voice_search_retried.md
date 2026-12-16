# episodes_voice_search_retried

**Tier:** P2 | **Domain:** Episodes

Captures the user trying the voice search again after it didn't catch what was said.

## When it fires

The user taps "Try again" on the voice search sheet showing "Didn't catch that".

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnVoiceSearchRetry`

## Parameters

None.

## Notes

- Related: [episodes_voice_search_started](episodes_voice_search_started.md), [episodes_voice_search_recognized](episodes_voice_search_recognized.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_voice_search_retried](books_voice_search_retried.md).
