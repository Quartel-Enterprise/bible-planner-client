# episode_player_parts_toggled

**Tier:** P2 | **Domain:** Episodes

"In this episode", the list of the episode's named parts under its actions on the watch page, was opened or closed.
How often it is opened tells us whether people use the parts to find their way around an episode.

## When it fires

Tap on the "In this episode" header, on Android, iPhone, iPad, Mac and the web. Episodes whose timeline names no
parts don't show the section, so it never fires for them.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnTimelinePartsToggle`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_expanded` | string | `"true"` | Whether the section is open after the tap |

## Notes

- The section opens and closes on each platform, so the ViewModel only tracks the tap. A tap on a part sends
  [episode_player_control_clicked](episode_player_control_clicked.md) with `control` `timeline_part`.
