# episode_player_countdown_cancelled

**Tier:** P2 | **Domain:** Episodes

The countdown to the next episode was cancelled.

## When it fires

Tap on Cancel while the end of an episode counts down to the next one.

The same on the watch.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnCountdownCancelClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnCountdownCancelClick`

## Parameters

None.
