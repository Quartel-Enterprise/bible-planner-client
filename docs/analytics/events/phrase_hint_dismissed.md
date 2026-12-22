# phrase_hint_dismissed

**Tier:** P2 | **Domain:** Verse annotations

The one-off hint about holding a word was closed by hand.

## When it fires

The user taps "Got it" in the reader's hint.

## Trigger source

`feature/read/.../presentation/selection/ReadSelectionHandler.kt` — `ReadPhraseUiEvent.OnPhraseHintDismissClick`

## Parameters

None.

## Notes

- The hint also goes away for good once the user selects a phrase by holding or dragging, which is [phrase_selected](phrase_selected.md).
