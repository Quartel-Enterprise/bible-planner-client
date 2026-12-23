# episode_player_control_clicked

**Tier:** P2 | **Domain:** Episodes

A playback control of the episode player was used.

## When it fires

Play/pause, a double tap or click on either side of the stage (±10 s), the ±10 s buttons of the tabletop and landscape transport, the keys that play, skip or seek (once for a held key, on its first press), a jump with the progress bar, a tap on a transcript line or on a part of "In this episode", Try again on a failure (or Play on an episode that stopped playing), or Listen again once the episode ended.

On the watch, play/pause, the ±10 s buttons and Try again.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnPlayPauseClick` (manual), `OnSkipForwardClick`, `OnSkipBackwardClick`, `OnSkipBy` (the arrows, J and L), `OnSeek`, `OnTranscriptLineClick`, `OnTimelinePartClick`, `OnRetryClick`, `OnReplayClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnPlayPauseClick` (manual), `OnSkipForwardClick`, `OnSkipBackwardClick` and `OnRetryClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `control` | string | `pause` | `play` \| `pause` \| `skip_forward` \| `skip_backward` \| `seek` \| `transcript_line` \| `timeline_part` \| `retry` \| `replay` |

## Notes

- Controls used from the notification, lock screen or headphones are not tracked.
