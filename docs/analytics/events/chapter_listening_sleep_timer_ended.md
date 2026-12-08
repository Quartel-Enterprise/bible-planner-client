# chapter_listening_sleep_timer_ended

**Tier:** P2 | **Domain:** Listening

The sleep timer stopped the reading of a chapter or an episode.

## When it fires

A 15 or 30 minute timer ran out while reading a chapter or playing an episode, or the end of chapter timer reached the end of the chapter (or, for an episode, the end of the episode).

## Trigger source

`core/chapter_listening/.../domain/controller/ListeningSleepTimer.kt` — `end`, called when the countdown runs out (`ListeningPlayback`) and when the chapter ends under the end-of-chapter option (`ChapterListeningControllerImpl.onSegmentFinished`); for episodes, `EpisodePlaybackControllerImpl.onSleepTimerElapsed` and `finish`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `countdown` | `countdown` (a 15 or 30 minute timer) \| `end_of_chapter` \| `end_of_episode` (the end of chapter option reaching the end of an episode) |
