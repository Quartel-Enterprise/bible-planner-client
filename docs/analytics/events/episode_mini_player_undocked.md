# episode_mini_player_undocked

**Tier:** P2 | **Domain:** Episodes

The episode's mini player, docked at a side as a small tab, was brought back to its corner.

## When it fires

Tap (or click) on the docked tab, labeled "Show the mini player".

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodeMiniPlayerViewModel.kt` — `EpisodeMiniPlayerUiEvent` `OnDockedTabClick`

## Parameters

None.

## Notes

- Dragging the tab back out is `episode_mini_player_moved` with `is_docked` `"false"`.
