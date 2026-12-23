# episode_player_sleep_timer_set

**Tier:** P2 | **Domain:** Episodes

A sleep timer option was chosen in the episode player.

## When it fires

Tap on a chip of the sleep timer sheet.

On the watch, a tap on Sleep timer, which goes to the next option.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSleepTimerClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnSleepTimerClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `thirty_minutes` | `off` \| `fifteen_minutes` \| `thirty_minutes` \| `end_of_chapter` (the end of the episode here) |

## Notes

- The end of the timer is [chapter_listening_sleep_timer_ended](chapter_listening_sleep_timer_ended.md), shared with chapter listening, whose `option` is `end_of_episode` when the timer stops an episode at its end.
