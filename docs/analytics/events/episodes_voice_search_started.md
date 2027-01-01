# episodes_voice_search_started

**Tier:** P2 | **Domain:** Episodes

Captures the user starting a voice search on the Episodes tab. Compared with [episodes_search_used](episodes_search_used.md), it shows how many searches are spoken rather than typed.

## When it fires

The user taps the microphone of the Episodes search: inside the search field on Android, iOS and the web (only in browsers that recognize speech), and beside the Episodes search field on the Mac. On iOS and the Mac it shows only while the search is empty.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnVoiceSearchClick`

## Parameters

None.

## Notes

- The microphone permission prompt, if the system shows one, comes after this event.
- Related: [episodes_voice_search_started](episodes_voice_search_started.md), [episodes_voice_search_recognized](episodes_voice_search_recognized.md), [episodes_voice_search_failed](episodes_voice_search_failed.md).
- The Books tab reports the same action as [books_voice_search_started](books_voice_search_started.md).
