# watch_audio_output_clicked

**Tier:** P2 | **Domain:** Listening

The person chose where the watch plays, from the screen shown when nothing suitable is connected.

## When it fires

Tap on Connect headphones or on Use the watch's speaker, before a chapter or an episode plays on the watch.

## Trigger source

`core/watch/.../presentation/listening/WatchListeningPresenter.kt` — `WatchListeningUiEvent.OnConnectHeadphonesClick` and
`OnUseSpeakerClick`.

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnConnectHeadphonesClick` and `OnUseSpeakerClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `output` | string | `headphones` | `headphones` \| `speaker` |

## Notes

- Both only open the system's own screen; what was picked there is not known.
- The speaker is offered from Android 15 on, on a watch that has one.
