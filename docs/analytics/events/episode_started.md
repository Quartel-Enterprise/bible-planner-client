# episode_started

**Tier:** P1 | **Domain:** Episodes

Captures an episode starting to play. It is the top of the episode completion funnel and the denominator of [episode_milestone_reached](episode_milestone_reached.md): the media team reads the two together to revisit the 12–15 minute episode length.

## When it fires

The episode's audio first plays after it was started (from a series, a continue button, the player's next episode or the mini player), once per play-through. A pause and resume, a call that interrupts it, a lost connection the player recovers from, or a seek does not fire it again. Playing it again after it reached its end, from the start or from where it was sought to, starts a new play-through and fires it again. An episode started paused fires it when it is first played; one whose audio can't be loaded never fires it.

It is tracked in the playback controller, not on a screen, so it also counts an episode started or resumed from the lock screen, a headset or the mini player.

## Trigger source

`core/chapter_listening/src/commonMain/kotlin/com/quare/bibleplanner/core/chapterlistening/domain/episode/EpisodeListeningAnalyticsTracker.kt` — `onPlaying`, called from `EpisodePlaybackControllerImpl.play`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode; `0` is a book's introduction |
| `language` | string | `pt-BR` | The language the episode plays in |
| `duration_seconds` | int | `812` | The episode's length, in whole seconds |
| `start_percent` | int | `40` | Where it started, as a whole percent of its length: `0` for the beginning, more when it resumes a saved place |

## Notes

- Not tied to a `UiEvent`: the click that starts it is [episode_clicked](episode_clicked.md) (or the continue and mini player events); this one is the audio actually playing.
- Each start of an episode is a new play-through, so one resumed where it was left fires this event again, with a `start_percent` above `0`. Count unique users per `book_id` and `episode_number` for reach.
