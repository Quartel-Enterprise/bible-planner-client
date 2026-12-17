# episodes_microphone_menu_opened

**Tier:** P2 | **Domain:** Episodes

Captures the person opening the microphone picker of the voice search.

## When it fires

The user opens the "Microphone" menu on the voice search sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnMicrophoneMenuOpen`

## Parameters

None.

## Notes

- Web only: SwiftUI's `Picker` doesn't report opening or closing, so the Mac never sends it.
- Related: [episodes_microphone_selected](episodes_microphone_selected.md), [episodes_microphone_menu_dismissed](episodes_microphone_menu_dismissed.md).
- The Books tab reports the same action as [books_microphone_menu_opened](books_microphone_menu_opened.md).
