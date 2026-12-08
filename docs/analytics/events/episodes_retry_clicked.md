# episodes_retry_clicked

**Tier:** P2 | **Domain:** Episodes

Captures the user retrying after the episodes failed to load (no connection, a server error).

## When it fires

User taps Retry on the Episodes tab, when no series could be loaded, or on a series screen whose series failed to load.

## Trigger source

- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodesViewModel.kt` — `EpisodesUiEvent.OnRetryClick`
- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt` — `EpisodeSeriesUiEvent.OnRetryClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `screen` | string | `episodes_tab` | Where the retry was tapped: `episodes_tab` \| `episode_series` |

## Notes

- A high rate next to few series views points at the episodes function failing, not only at a lost connection.
