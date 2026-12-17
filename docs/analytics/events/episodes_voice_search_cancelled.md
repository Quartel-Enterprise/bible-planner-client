# episodes_voice_search_cancelled

**Tier:** P2 | **Domain:** Episodes

Captures the user giving up on a voice search.

## When it fires

The user closes the voice search sheet with Cancel, or by dismissing it (swipe down, Escape, a tap outside), while it listens or after it didn't understand.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnVoiceSearchCancel`

## Parameters

None.

## Notes

- Not sent for a cancel that arrives after the sheet already closed, nor when the platform loses its recognizer (the screen was recreated mid-session): that one is `OnVoiceSearchInterrupted`, not tracked.
- Related: [episodes_voice_search_started](episodes_voice_search_started.md), [episodes_voice_search_recognized](episodes_voice_search_recognized.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_voice_search_cancelled](books_voice_search_cancelled.md).
