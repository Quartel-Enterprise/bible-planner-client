# chapter_listening_free_unlocked

**Tier:** P1 | **Domain:** Listening

A free user got the day's free chapter without watching a video, because no rewarded video could be offered.

## When it fires

A free user asks to listen to a locked chapter while rewarded videos are off (Remote Config `rewarded_ads_enabled`, or no video left today) and the free chapters of the day (Remote Config `listening_free_daily_limit`, default 1; 0 turns them off) aren't used up yet. The chapter is unlocked for today and starts playing right away.

It also fires when the video is on but fails to load, and the person takes the free chapter from the unlock sheet instead (right after [unlock_without_video_clicked](unlock_without_video_clicked.md)).

## Trigger source

`core/chapter_listening/.../domain/usecase/impl/UnlockFreeChapterListeningUseCase.kt`, from `ChapterListeningGate` in `feature/read` (no video to offer, or the unlock sheet reports `StudyUnlockResultModel.UNLOCKED_WITHOUT_VIDEO`) or from `RequestChapterListeningUseCase`, the gate of the platforms that never offer a video.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | Book of the chapter, lowercased `BookId` |
| `chapter_number` | int | `3` | Chapter number |

## Notes

- The free chapters and the ones unlocked with a video are counted apart, so a video never spends the day's free chapter.
- The server counts both for the account, on every device (`get-chapter-listening-status`). While it can't be asked, the unlocks stored on the device and the same Remote Config limits answer.
- A chapter whose audio never comes gives its free unlock back, so the next one asked for that day sends the event again.
- It is sent by a use case of `core/chapter_listening`, like the player's own events, so the clicks that lead to it don't declare it in their `Track.Manual` names.
