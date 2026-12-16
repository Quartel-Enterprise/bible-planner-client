# episode_mini_player_control_clicked

**Tier:** P2 | **Domain:** Episodes

A playback control of the episode's mini player was used.

## When it fires

Play/pause (Try again while the episode couldn't load, Listen again once it ended) or the +10 s button.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeMiniPlayerViewModel.kt` — `EpisodeMiniPlayerUiEvent` `OnPlayPauseClick` (manual), `OnSkipForwardClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `control` | string | `pause` | `play` \| `pause` \| `retry` \| `replay` \| `skip_forward` |

## Notes

- The same controls in the episode player are `episode_player_control_clicked`.
- Controls used from the notification, lock screen or headphones are not tracked.
