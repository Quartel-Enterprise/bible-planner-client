# episodes_filter_toggled

**Tier:** P2 | **Domain:** Episodes

Captures the person turning one of the Episodes tab's filters on or off: a testament, how far they got in a series, or the series with a downloaded episode. Shows which slices of the catalog people look for.

## When it fires

The person taps an option in the Episodes filter menu. Options of one kind exclude each other (Old or New
Testament; Not started, In progress or Completed), so turning one on turns the other of its kind off without an
event of its own.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeListOptions.kt` (from `EpisodesViewModel`) — `EpisodesUiEvent.OnToggleFilter(filterType: EpisodeFilterType)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `filter_type` | string | `in_progress` | The toggled `EpisodeFilterType`: `old_testament` \| `new_testament` \| `not_started` \| `in_progress` \| `completed` \| `downloaded` |
| `is_active` | string | `"true"` | The filter's state after the toggle |

## Notes

- `downloaded` is only offered where episodes can be downloaded (not on the web).
- Related: [episodes_sort_changed](episodes_sort_changed.md), [episodes_filter_menu_opened](episodes_filter_menu_opened.md).
