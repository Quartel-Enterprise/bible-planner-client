# episode_player_next_clicked

**Tier:** P1 | **Domain:** Episodes

The person asked for the next episode of the series from the player.

## When it fires

Tap on the next episode button in the middle of the stage's controls, on the Up next card, on Listen now at the end of an episode, on See Pro when the next one is locked, or on the next button of the Android or web Picture-in-Picture window (which also logs [episode_pip_control_clicked](episode_pip_control_clicked.md), and only shows for a next episode the person can play). A locked one opens the paywall and logs [episode_locked](episode_locked.md) too. The Shift+N key sends it too, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, as does the entry of the Mac's and the iPad's Episode menu. The next episode starting by itself after the countdown is not logged here.

On the watch, the next episode in the player or in its options, and Listen now at the end of an episode.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnNextEpisodeClick` (manual: the next episode comes from the series)

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnNextClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `2` | The next episode |
| `is_locked` | string | `"true"` | Whether it is locked (Pro, for a user without Pro) |
