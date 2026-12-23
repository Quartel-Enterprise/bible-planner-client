# episode_player_reference_clicked

**Tier:** P1 | **Domain:** Episodes

A Bible reference on the video stage was tapped.

## When it fires

Tap on the reference under a title or a quote of the stage. It opens the reader in the person's Bible version.

On the watch, "Read Genesis 3" under the player: the first chapter the episode talks about, opened on the watch.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnReferenceClick` (manual: the book and chapter are known once the reference is read)

`core/watch/.../presentation/episodeplayer/WatchEpisodePlayerPresenter.kt` — `WatchEpisodePlayerUiEvent.OnReadChapterClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The book referenced, its `BookId` lowercased; missing when the reference couldn't be read |
| `chapter_number` | int | `1` | The chapter referenced; missing when the reference couldn't be read |
