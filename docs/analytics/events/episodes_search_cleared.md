# episodes_search_cleared

**Tier:** P2 | **Domain:** Episodes

Captures the user tapping the clear (X) button of the Episodes search field.

## When it fires

User taps the clear button on the search field of the Episodes tab.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnSearchClear`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- A search still waiting for its debounce is dropped, so a cleared search never logs [episodes_search_used](episodes_search_used.md).
- The SwiftUI Episodes tab on iOS and macOS clears the search with the search field's own clear and Cancel buttons,
  which send an empty `OnSearchQueryChange` instead, so the Apple apps never send it.
