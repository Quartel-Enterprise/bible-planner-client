# episode_pip_control_clicked

**Tier:** P2 | **Domain:** Episodes

A control of the episode's Picture-in-Picture window was used.

## When it fires

Android: the window's back 10 s, play/pause or next episode button (next only shows for an episode the person can
play). iOS: the window's play/pause or skip ±10 s buttons. Web: the window's skip ±10 s, play/pause or next
episode button; the keys pressed in it count as the watch page's ([episode_player_shortcut_used](episode_player_shortcut_used.md)), and its Try again and Listen again count as the watch page's own
(`episode_player_control_clicked`, `retry` or `replay`). The system's own expand and close buttons are not tracked.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnPictureInPictureControlClick` (manual)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `control` | string | `pause` | `play` \| `pause` \| `skip_backward` \| `skip_forward` \| `next` |

## Notes

- The same controls on the watch page are `episode_player_control_clicked` and `episode_player_next_clicked`.
- `next` plays through the watch page's own next button, so it also logs `episode_player_next_clicked` (with its `is_locked`).
- The web tracks it too, though it binds `SilentAnalyticsService`, so nothing is sent from there yet.
