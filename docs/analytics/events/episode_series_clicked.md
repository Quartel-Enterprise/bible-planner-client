# episode_series_clicked

**Tier:** P1 | **Domain:** Episodes

Captures the user opening a book's series of episodes. It is the top of the episodes funnel: series opened, then episodes played.

## When it fires

User taps a book on the Episodes tab, or the series card on a book's page (Books › a book, between the synopsis and the chapters).

## Trigger source

- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnBookClick` (automatic, `source = "episodes_tab"`)
- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/BookEpisodesSectionViewModel.kt` — `BookEpisodesSectionUiEvent.OnCardClick` (`source = "book_details"`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `source` | string | `episodes_tab` | Where the series was opened from: `episodes_tab` \| `book_details` |

## Notes

- The series screen that opens logs its own [screen_view](screen_view.md) as `episode_series`.
