# verse_selection_cleared

**Tier:** P2 | **Domain:** Verse annotations

The user dismissed the selection panel without highlighting, saving, noting, copying or sharing — the drop-off point of the annotation funnel.

## When it fires

The user taps the close button on the selection panel, or presses Escape on the web. On Apple, a tap around the verses (the chapter's header, a section heading, the margins) with a phrase selected fires it too.

## Trigger source

- `feature/verse/selection_menu/.../presentation/VerseSelectionViewModel.kt` — `VerseSelectionUiEvent.OnClearSelectionClick`
- `feature/read/.../presentation/selection/ReadSelectionHandler.kt` — `ReadPhraseUiEvent.OnOutsideTextClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

No parameters.

## Notes

- Tapping the last selected verse a second time also empties the selection, but reports [verse_selection_toggled](verse_selection_toggled.md) with `verse_count=0` instead.
