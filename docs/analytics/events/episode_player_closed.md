# episode_player_closed

**Tier:** P2 | **Domain:** Episodes

The episode player was closed.

## When it fires

Tap on the close arrow at the top of the player, or press of the `I` key, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, or its entry in the Mac's and the iPad's Episode menu. The episode keeps playing.

On the watch, Dismiss at the end of an episode, which stops the player.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnCloseClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnDismissClick`

## Parameters

None.

## Notes

- The system back is not tracked.
