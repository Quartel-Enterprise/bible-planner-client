# episodes_microphone_menu_dismissed

**Tier:** P2 | **Domain:** Episodes

Captures the microphone picker of the voice search closing.

## When it fires

The "Microphone" menu closes, with or without a pick.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnMicrophoneMenuDismiss`

## Parameters

None.

## Notes

- Web only, as [episodes_microphone_menu_opened](episodes_microphone_menu_opened.md).
- The Books tab reports the same action as [books_microphone_menu_dismissed](books_microphone_menu_dismissed.md).
