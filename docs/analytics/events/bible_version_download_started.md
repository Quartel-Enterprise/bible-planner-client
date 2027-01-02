# bible_version_download_started

**Tier:** P1 | **Domain:** BibleVersions

Captures the user starting (or resuming) a Bible version download. Demand per version plus the resume rate shows which translations users want offline and how often large downloads get interrupted.

## When it fires

The user taps download on a version in the selector, taps resume on a paused download, or taps the download/resume button on the reader's chapter-not-downloaded state. On Windows, also when the first chapter someone opens downloads the version by itself (`source=first_reading`), only for who never downloaded one.

## Trigger source

`feature/preferences/bible_version/.../presentation/BibleVersionViewModel.kt` — two UiEvents, both delegating to `BibleVersionDownloaderFacade.downloadVersion(id)`:

- `BibleVersionUiEvent.OnDownload(id)` — fresh start (`is_resume=false`)
- `BibleVersionUiEvent.OnResume(id)` — resuming a paused download (`is_resume=true`)

`feature/read/.../presentation/download/ReadVersionDownloader.kt` — `ReadUiEvent.OnDownloadSelectedVersionClick`, from the chapter-not-downloaded state; downloads the selected version (`source=reader`, `is_resume` reflects whether the download was paused or had stalled). The first reading's download sends `source=first_reading` and no `UiEvent`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `version_id` | string | `nvi` | Bible version identifier |
| `is_resume` | string | `"false"` | `true` when resuming a paused or stalled download, `false` on a fresh start |
| `source` | string | `reader` | Only sent from the reader: `reader` for its button, `first_reading` for the download that starts by itself; absent when fired from the version selector |

## Notes

- One event with `is_resume` instead of separate start/resume events, per the toggle-style convention in the README.
- Interrupted downloads resume on their own (WorkManager on Android; on iOS `IosBibleVersionDownloaderFacade.resumeInterruptedDownloads` at launch and on returning to the foreground; on Windows `ResumeInterruptedBibleVersionDownloads` at launch); that is system-initiated and not logged — this event tracks user intent only.
- Outcomes: [bible_version_download_completed](bible_version_download_completed.md), [bible_version_download_failed](bible_version_download_failed.md), or a user pause ([bible_version_download_paused](bible_version_download_paused.md)).
