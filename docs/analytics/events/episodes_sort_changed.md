# episodes_sort_changed

**Tier:** P2 | **Domain:** Episodes

Captures the person ordering the Episodes tab's series by name instead of the Bible's order. Mirrors [books_sort_changed](books_sort_changed.md), so the two tabs' sort usage compare directly.

## When it fires

The person picks an order in the Episodes sort menu that turns it on. Picking the order already on turns it off,
back to the Bible's groups, and sends nothing.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeListOptions.kt` (from `EpisodesViewModel`) — `EpisodesUiEvent.OnSortOrderSelect(sortOrder: NameSortOrder)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `sort_order` | string | `alphabetical_ascending` | The `NameSortOrder` now on: `alphabetical_ascending` \| `alphabetical_descending` |

## Notes

- Related: [episodes_filter_toggled](episodes_filter_toggled.md), [episodes_sort_menu_opened](episodes_sort_menu_opened.md).
