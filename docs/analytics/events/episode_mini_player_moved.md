# episode_mini_player_moved

**Tier:** P2 | **Domain:** Episodes

The episode's mini player was dragged and let go: its video went to a corner, or, flung past a side, docked there as
a small tab.

## When it fires

The end of a drag of the mini player's video (a touch on Android and iOS, the mouse on the Mac and the web), or of its
docked tab.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeMiniPlayerViewModel.kt` — `EpisodeMiniPlayerUiEvent` `OnDragEnd` (manual)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `corner` | string | `top_end` | Where the video rests: `top_start` \| `top_end` \| `bottom_start` \| `bottom_end`. Start and end follow the language's direction. Docked, the side and height of its tab |
| `is_docked` | string | `"false"` | Whether it was flung past a side and docked there as a tab |

## Notes

- Fires on every drag let go, even one that lands back where it was.
- The tab's tap that brings the video back is `episode_mini_player_undocked`.
