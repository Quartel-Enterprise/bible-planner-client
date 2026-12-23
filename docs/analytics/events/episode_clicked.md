# episode_clicked

**Tier:** P1 | **Domain:** Episodes

Captures the user tapping an episode in a series. With [episode_locked](episode_locked.md) it shows how often a free user reaches for a Pro episode.

## When it fires

User taps an episode row on the series screen: it plays, toggles play and pause when it is the episode already in the player, or opens the paywall when it is locked. Or taps a row of the series inside the player (`source = "episode_player"`): it plays there without leaving the screen, does nothing when it is the episode already playing, or opens the paywall when it is locked. Or, on an episode's share link opened on the web that names a Pro episode, taps "Listen to episode 0" (`source = "episode_link"`): the book's free introduction plays. Or, on the Episodes tab, searches for a Bible reference ("genesis 3") and taps one of the episodes it points at, or presses the keyboard's search key to play the first one (`source = "episodes_search"`).

On the watch, a tap on a row of the list of episodes, which opens its player.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeSeriesViewModel.kt` — `EpisodeSeriesUiEvent.OnEpisodeClick`; `EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent.OnEpisodeRowClick`; `EpisodeLinkViewModel.kt` — `EpisodeLinkUiEvent.OnIntroClick`; `EpisodesViewModel.kt` — `EpisodesUiEvent.OnSearchEpisodeClick` and `EpisodesUiEvent.OnSearchSubmit`

`core/watch/.../presentation/episodelist/WatchEpisodeListPresenter.kt` — `WatchEpisodeListUiEvent.OnEpisodeClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode tapped; `0` is a book's introduction, the only free episode |
| `is_locked` | string | `"true"` | Whether the episode was locked (Pro, for a user without Pro) |
| `source` | string | `episode_series` | Where the episode was tapped: `episode_series` \| `episode_player` \| `episode_link` \| `episodes_search` \| `watch_episode_list` |
