# chapter_listening_player_opened

**Tier:** P2 | **Domain:** Listening

The expanded player was opened from the mini player, or, on the Wear OS app, from the button of the home pages.

## When it fires

Tap on the title of the mini player. On the watch, tap on what is playing, at the top of Today or Episodes.

## Trigger source

`feature/read/.../presentation/listening/ReadListeningViewModel.kt` and `miniplayer/ListeningMiniPlayerViewModel.kt` — `ReadListeningUiEvent.OnMiniPlayerClick`.

On the Wear OS app: `core/watch/.../presentation/nowplaying/WatchNowPlayingPresenter.kt` — `WatchNowPlayingUiEvent.OnClick`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `mini_player` | `mini_player` \| `watch_home`; opening it from an active entry point is [chapter_listening_entry_clicked](chapter_listening_entry_clicked.md) with `is_active=true` |

## Notes

- The matching impression is [screen_view](screen_view.md) with `screen_name=chapter_listening_player`, or
  `watch_listening` on the watch.
- Opening it from the watch face, the recents or the system's media controls only logs that `screen_view`.
- On a wide window with a panel beside the reader, the tap turns that panel to the player instead of opening the
  sheet, so there is no `screen_view`, and the event also fires when the panel already shows the player.
