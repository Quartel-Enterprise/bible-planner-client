import WatchShared

struct WatchEpisodeRoute: Hashable {
    let bookId: BookId
    let episodeNumber: Int
}

/// The passage an episode talks about.
struct WatchChapterRoute: Hashable {
    let bookId: BookId
    let chapterNumber: Int
}
