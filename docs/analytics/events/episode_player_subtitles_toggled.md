# episode_player_subtitles_toggled

**Tier:** P2 | **Domain:** Episodes

The subtitles over the video were turned on or off.

## When it fires

Tap on Show subtitles in the subtitles sheet.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSubtitlesToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"false"` | Whether subtitles show after the tap |

## Notes

- On by default; the choice lasts while the player is open.
