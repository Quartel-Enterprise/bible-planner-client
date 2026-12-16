# episode_download_failed

**Tier:** P1 | **Domain:** Episodes

Captures a download of an episode that couldn't finish, and why, so connection problems, refusals and full disks can be told apart.

## When it fires

The download stops with an error. A cancel by the person isn't a failure and sends [episode_download_cancelled](episode_download_cancelled.md) instead. The series screen, when open, shows a snackbar.

A lost connection keeps the bytes already downloaded, and the download resumes from them at the next launch, on iOS on coming back to the app, and on Android once the connection is back. A download the app resumed on its own that is still offline doesn't fire this event: it keeps waiting for the connection. Any other failure of a resumed download fires it once, as a new one does.

## Trigger source

`core/episodes/src/commonMain/kotlin/com/quare/bibleplanner/core/episodes/domain/coordinator/EpisodeDownloadCoordinatorImpl.kt` — `report`, after `EpisodeDownloadRepository.download` fails

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book of the series, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode |
| `language` | string | `pt-BR` | The language being downloaded |
| `reason` | string | `no_connection` | `no_connection` \| `login_required` \| `pro_required` \| `not_found` \| `unavailable` \| `app_check_rejected` (Firebase App Check refused the app) \| `no_storage` (not enough space on the device) |

## Notes

- `pro_required` and `login_required` come from `get-episode-access`, which checks Pro on the server: a Pro that lapsed after the app last saw it.
