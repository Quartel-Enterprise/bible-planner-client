# episode_milestone_reached

**Tier:** P1 | **Domain:** Episodes

Captures how far an episode was heard: 25, 50, 75 or 100 percent of its length. With [episode_started](episode_started.md) it gives the completion curve per episode, which the media team uses to revisit the 12–15 minute episode length.

## When it fires

Playback moves across a quarter of the episode's length, at most once per threshold per play-through. `100` fires when the player reaches the end of the episode, also when the audio ends up to 15 s short of the episode's listed length; a stream that ends earlier than that fires nothing more.

A milestone counts only when the audio plays across it:

- A seek (the seek bar, the 15 s skips, the lock screen's or a headset's seek) moves the position without firing the milestones it skips. Seeking from 10% to 80% fires neither `25`, `50` nor `75`; playing on from there fires `100` at the end.
- A move between two reads of the player's position (taken every 200 ms) longer than that time could play at the fastest speed (2×), plus 1 s, counts as a seek. So a seek the player applies a read or two late, or several seeks in a row, don't fire what they skipped, while reads delayed in the background (a stalled timer) still count what played meanwhile. A scrub shorter than about 1.4 s across a quarter counts as heard.
- What played between the last read and a pause, a call, a failure, a seek or leaving the episode still counts, except on an account change: the analytics identity has already moved on, so the previous account's last moment isn't sent.
- A seek straight to the end doesn't fire `100`.
- A milestone already fired in the play-through doesn't fire again after seeking back and playing over it.
- An episode resumed from a saved place starts a new play-through there, so milestones before that place don't fire.

A play-through starts with each start of an episode and with playing it again after it reached its end (also after seeking in the finished episode); see [episode_started](episode_started.md).

It is tracked in the playback controller, not on a screen, so it counts with the screen off, the app in the background, the mini player or the lock screen.

## Trigger source

`core/chapter_listening/src/commonMain/kotlin/com/quare/bibleplanner/core/chapterlistening/domain/episode/EpisodeListeningAnalyticsTracker.kt` — `onPlayed`, called from `EpisodePlaybackControllerImpl`'s position ticks and the places playback stops, and `onEnded`, from `finish`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode; `0` is a book's introduction |
| `language` | string | `pt-BR` | The language the episode plays in |
| `duration_seconds` | int | `812` | The episode's length, in whole seconds |
| `percent` | int | `50` | Threshold crossed: `25` \| `50` \| `75` \| `100` |

## Notes

- Not tied to a `UiEvent`: playback moves on with no screen involved.
- Each milestone fires on its own: a play-through heard to the end sends four events.
- Since a seek skips milestones, the curve measures what was heard in order, not where people ended up.
