# episode_player_subtitles_toggled

**Tier:** P2 | **Domain:** Episodes

The subtitles over the video were turned on or off.

## When it fires

Tap on the Show subtitles switch in the gear's Player settings sheet, on Android, iOS, iPadOS, macOS and the web, or on the subtitles button over the video (or in the button row under it where the video draws no controls of its own). The `C` key does it too, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, as does its entry in the Mac's and the iPad's Episode menu.

On the watch, the Show captions switch.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnSubtitlesToggle`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnCaptionToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"false"` | Whether subtitles show after the tap |

## Notes

- On by default; the choice lasts until it is changed or the app closes, and isn't saved on the device. On the watch it lasts while the player is open.
