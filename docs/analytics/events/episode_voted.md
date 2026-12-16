# episode_voted

**Tier:** P1 | **Domain:** Episodes

Captures the person liking or disliking an episode with the thumbs up / thumbs down on its watch page, or clearing
their vote. There is no counter in the app: this event and the `episode_votes` table are where the votes are read.

## When it fires

- The thumbs up or the thumbs down under the episode's title is tapped, in every watch page layout (Android, iPhone,
  iPad, Mac, web). Tapping the one already chosen clears the vote; tapping the other one switches it.
- Signed out, the tap opens the login and fires this event with `is_logged_in` `"false"`; the vote is kept on the
  device and saved if an account signs in within 10 minutes of the tap (on the web too, after the sign-in page
  reloads), without a second event.
- A signed-in session whose refresh failed (offline, a server error) also fires it with `is_logged_in` `"false"`, but
  opens no login: the tap shows the failure message and saves nothing.

## Trigger source

- `feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlayerVoteActions.kt` — reached from `EpisodePlayerUiEvent.OnVoteClick`, `Track.Manual` (the resulting vote depends on the vote already shown)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode voted on |
| `vote` | string | `like` | The vote after the tap: `like` \| `dislike` \| `none` (cleared) |
| `is_logged_in` | string | `"true"` | `"false"` when no account could save the tap: it opened the login, or the session's refresh had failed |

## Notes

- Fired on the tap, before the server answers; a vote the server refuses goes back on screen with a message, and is
  not reported again.
