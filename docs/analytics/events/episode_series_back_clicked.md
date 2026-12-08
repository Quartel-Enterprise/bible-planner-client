# episode_series_back_clicked

**Tier:** P2 | **Domain:** Episodes

Captures the user leaving a series screen with its back button, or closing it from the panel beside the Episodes tab on a wide window.

## When it fires

User taps the back arrow of the series screen, or the close (X) button of the series open beside the list.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt` — `EpisodeSeriesUiEvent.OnBackClick` (`is_beside_list = false`) and `EpisodeSeriesUiEvent.OnCloseClick` (`is_beside_list = true`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `is_beside_list` | string | `"false"` | Whether the series was open in the panel beside the Episodes tab |

## Notes

- The system back gesture isn't a click and isn't logged here.
