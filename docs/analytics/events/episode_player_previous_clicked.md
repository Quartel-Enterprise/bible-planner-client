# episode_player_previous_clicked

**Tier:** P2 | **Domain:** Episodes

The person asked for the episode before this one from the player.

## When it fires

Tap on the previous episode button in the middle of the stage's controls (greyed out on the series' first episode), or press of the Shift+P key, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, or its entry in the Mac's and the iPad's Episode menu. A locked one opens the paywall and logs [episode_locked](episode_locked.md) too.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnPreviousEpisodeClick` (manual: the previous episode comes from the series)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `1` | The previous episode |
| `is_locked` | string | `"false"` | Whether it is locked (Pro, for a user without Pro) |
