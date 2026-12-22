# episode_player_transcript_opened

**Tier:** P2 | **Domain:** Episodes

The transcript panel of the episode player was opened.

## When it fires

Tap on Transcript in the player's action row, or press of the `R` key while it is closed, on the web, the Mac, and an iPad, an iPhone or an Android device with a keyboard, or its entry in the Mac's and the iPad's Episode menu.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnTranscriptOpen`

## Parameters

None.

## Notes

- Independent of "Audio only": the transcript opens over the series list whether the video shows or not. Closing it sends [episode_player_transcript_closed](episode_player_transcript_closed.md).
