# watch_audio_output_clicked

**Tier:** P2 | **Domain:** Listening

The person went to choose where the watch plays, from the screen shown when nothing suitable is connected or from the player.

## When it fires

Tap on Connect headphones or on Use the watch's speaker, before a chapter or an episode plays on the watch. In the player, tap on Output, in the sound screen on Wear OS and in the options on the Apple Watch.

## Trigger source

`core/watch/.../presentation/listening/WatchListeningPresenter.kt` — `WatchListeningUiEvent.OnConnectHeadphonesClick`,
`OnUseSpeakerClick` and `OnOutputClick`.

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnConnectHeadphonesClick`, `OnUseSpeakerClick` and `OnOutputClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `output` | string | `headphones` | `headphones` \| `speaker` \| `picker` (Output, in the player) |

## Notes

- All of them only open the system's own screen; what was picked there is not known.
- The speaker is offered from Android 15 on, on a watch that has one.
