# episode_link_opened

**Tier:** P1 | **Domain:** Episodes

Captures the app opening an episode's share link (`https://www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>`) from outside it: an App Link on Android, a universal link on the iPhone, the iPad and the Mac. With `result` it shows how many shared links play, hit the paywall or lead nowhere.

## When it fires

Once per link, after the app read it and decided what to do, at launch or while it runs: the episode started and its player opened (`played`), a Pro episode for a free or signed-out person opened the paywall (`locked`, with [episode_locked](episode_locked.md) too), the link names no book or episode, or one not published, and the Episodes tab shows with a message (`unavailable`), or the series couldn't load and the Episodes tab shows with a message (`failed`). A signed-in person whose Pro status arrives late, after `locked`, sends a second event with `played` once the paywall gives way to the episode (within 30 s). The web app opens the same links on its own and sends nothing (its analytics service is silent).

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeShareLinkOpener.kt` — `open`, called by Android's `MainActivity` (`onCreate`, `onNewIntent`) and by the iOS and macOS apps' `onOpenURL`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `result` | string | `played` | What the link did: `played` \| `locked` \| `unavailable` \| `failed` |
| `book_id` | string | `gen` | The link's book, its `BookId` lowercased; absent when the link's book or number couldn't be read |
| `episode_number` | int | `3` | The link's episode; absent with `book_id` |

## Notes

- Related: [episode_locked](episode_locked.md), [screen_view](screen_view.md) of the episode player.
