import WatchShared

struct WatchEpisodeRoute: Hashable {
    let bookId: BookId
    let episodeNumber: Int
    /// Going back to a paused episode leaves it paused, while tapping it to listen plays it.
    let shouldResume: Bool

    /// It only says how the player was opened: both ways lead to the same screen, which never opens twice.
    static func == (lhs: WatchEpisodeRoute, rhs: WatchEpisodeRoute) -> Bool {
        lhs.bookId == rhs.bookId && lhs.episodeNumber == rhs.episodeNumber
    }

    func hash(into hasher: inout Hasher) {
        hasher.combine(bookId)
        hasher.combine(episodeNumber)
    }
}

/// The passage an episode talks about.
struct WatchChapterRoute: Hashable {
    let bookId: BookId
    let chapterNumber: Int
}
