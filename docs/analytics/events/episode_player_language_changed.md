# episode_player_language_changed

**Tier:** P1 | **Domain:** Episodes

The audio language of the episode was switched.

## When it fires

Tap on a language in the audio language sheet. The episode restarts in that language at the same line of the script.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnLanguageClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `language` | string | `pt-BR` | The language picked: `en` \| `pt-BR` \| `es` |

## Notes

- Picking the language already playing only closes the sheet, and is still logged.
