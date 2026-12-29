# episode_locked

**Tier:** P1 | **Domain:** Episodes

Captures a user without Pro trying to play a Pro episode, or to download any episode. Only a book's introduction (episode 0) is free to play; every other episode needs Pro, and downloading needs Pro for every episode.

## When it fires

A locked episode is tapped, from its row (on the series screen or in the player's series list), from a continue button or from the player's next episode, or a row's download button is tapped without Pro (`source = "download"`). The paywall opens (`source = "episodes"`), and when signed out the login warning goes over it (`reason = "episodes"`).

On the watch, the player opened on a Pro episode without Pro. It opens no paywall: it offers to open it on the phone.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodeAccessGate.kt` — `requestAccess`, reached from `EpisodeSeriesUiEvent.OnEpisodeClick`, the three `OnContinueClick` events, `EpisodesUiEvent.OnProContinuationClick` and `EpisodePlayerUiEvent.OnNextEpisodeClick` / `OnEpisodeRowClick`, and `requestDownloadAccess`, reached from `EpisodeSeriesUiEvent.OnDownloadClick` and `EpisodePlayerUiEvent.OnDownloadClick`

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — once the server says the account is not Pro (always `reason = "not_pro"`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The locked episode |
| `reason` | string | `not_pro` | Why it was locked: `signed_out` (no account, so the login warning shows too) \| `not_pro` (signed in without Pro) |
| `source` | string | `download` | Only sent when a download was tapped (`download`); absent when an episode was played |

## Notes

- Related: [paywall_viewed](paywall_viewed.md) with `source = "episodes"`, [login_warning_shown](login_warning_shown.md) with `reason = "episodes"`.
