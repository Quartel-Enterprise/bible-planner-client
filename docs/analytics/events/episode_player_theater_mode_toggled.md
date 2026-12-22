# episode_player_theater_mode_toggled

**Tier:** P2 | **Domain:** Episodes

The theater mode of the episode player, which gives the video the full width of the page, was turned on or off.

## When it fires

Where the player has two columns: a click on the theater mode button of the video's bar, on the "Theater mode" or "Default view" entry of the video's right-click menu, or the `T` key on the web.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnTheaterModeToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | Whether the video takes the full width after the click |

## Notes

- Off by default; the choice is kept on the device (not synced), so the next player opens as this one was left.
