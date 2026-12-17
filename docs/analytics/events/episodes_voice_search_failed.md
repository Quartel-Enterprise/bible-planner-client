# episodes_voice_search_failed

**Tier:** P2 | **Domain:** Episodes

Captures a voice search that ended without a usable result, and why.

## When it fires

The voice search is listening and the recognizer reports an error, an empty result, or the microphone or speech recognition permission is denied.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnVoiceSearchFailure(failure: BookVoiceSearchFailure) and EpisodesUiEvent.OnVoiceSearchResult with an empty transcript`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reason` | string | `not_understood` \| `microphone_denied` \| `unavailable` | `not_understood`: nothing usable was heard (silence, noise, a lost connection); `microphone_denied`: the person or the system refused the microphone or speech recognition; `unavailable`: the device or browser can't recognize speech |

## Notes

- `not_understood` shows "Didn't catch that" with Try again; `microphone_denied` shows the "Microphone blocked" dialog; `unavailable` just closes the sheet.
- Related: [episodes_voice_search_started](episodes_voice_search_started.md), [episodes_voice_search_recognized](episodes_voice_search_recognized.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_voice_search_failed](books_voice_search_failed.md).
