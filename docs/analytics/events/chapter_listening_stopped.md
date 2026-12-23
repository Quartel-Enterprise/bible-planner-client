# chapter_listening_stopped

**Tier:** P2 | **Domain:** Listening

The person stopped listening.

## When it fires

Tap on the close button of the mini player.

## Trigger source

`feature/read/.../presentation/listening/ReadListeningViewModel.kt` (the reader's mini player) and
`feature/read/.../presentation/listening/miniplayer/ListeningMiniPlayerViewModel.kt` (the mini player over every other
screen) — `ReadListeningUiEvent.OnCloseClick`.

On the Wear OS app: `core/watch/.../presentation/listening/WatchListeningPresenter.kt` — `WatchListeningUiEvent.OnStopClick`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `surface` | string | `mini_player` | Where the control was used: `mini_player` (the bar over the reader, or over any other screen while a chapter plays) \| `player` (the expanded player sheet) \| `watch_player` (the Wear OS app) |

## Notes

- Closing the reader doesn't stop listening: the mini player stays over every screen until the person stops it.
