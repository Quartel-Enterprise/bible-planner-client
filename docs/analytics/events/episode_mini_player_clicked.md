# episode_mini_player_clicked

**Tier:** P1 | **Domain:** Episodes

The episode's mini player, which floats over every screen while an episode plays, was tapped.

## When it fires

Tap on the mini player's video, away from its play/pause and stop buttons. It opens the episode player where the platform draws it (Android, iOS, macOS and
the React web app); elsewhere (the shared Compose screens) the tap plays or pauses the episode instead.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeMiniPlayerViewModel.kt` — `EpisodeMiniPlayerUiEvent` `OnClick` (manual)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The episode's book, lowercased `BookId` name |
| `episode_number` | int | `3` | The episode's number in its series |
| `target` | string | `player` | `player` (opened the episode player) \| `playback` (no player screen on this platform: toggled playback) |

## Notes

- The `screen_view` of `episode_player` follows when the player opens.
