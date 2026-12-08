# episode_clicked

**Tier:** P1 | **Domain:** Episodes

Captures the user tapping an episode in a series. With [episode_locked](episode_locked.md) it shows how often a free user reaches for a Pro episode.

## When it fires

User taps an episode row on the series screen: it plays, toggles play and pause when it is the episode already in the player, or opens the paywall when it is locked.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt` — `EpisodeSeriesUiEvent.OnEpisodeClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode tapped; `0` is a book's introduction, the only free episode |
| `is_locked` | string | `"true"` | Whether the episode was locked (Pro, for a user without Pro) |
| `source` | string | `episode_series` | Where the episode was tapped: `episode_series` |
