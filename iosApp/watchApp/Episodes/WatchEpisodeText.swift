import WatchShared

/// A series counts from its introduction, which is called by its name; every other episode by its number.
extension WatchText {
    static func episodeSummary(_ state: WatchEpisodesUiStateLoaded) -> String {
        let bookName = WatchScreens.shared.getBookName(bookId: state.bookId)
        return isIntroduction(state.episodeNumber)
            ? text("episode_introduction_summary", bookName, Int(state.minutes))
            : text("episode_summary", bookName, Int(state.episodeNumber), Int(state.minutes))
    }

    static func episodeRowDetails(_ row: WatchEpisodeRowModel) -> String {
        isIntroduction(row.number)
            ? text("episode_introduction_row_details", Int(row.minutes))
            : text("episode_row_details", Int(row.number), Int(row.minutes))
    }

    /// An episode already playing, opened without a connection, doesn't know how many there are.
    static func episodePosition(_ state: WatchEpisodePlayerUiStatePlayer) -> String {
        guard !isIntroduction(state.episodeNumber) else { return text("episode_introduction") }
        let number = Int(state.episodeNumber)
        return state.episodeCount.map { text("episode_position", number, $0.intValue) } ?? text("episode_number", number)
    }

    private static func isIntroduction(_ episodeNumber: Int32) -> Bool {
        WatchScreens.shared.isIntroductionEpisode(episodeNumber: episodeNumber)
    }
}
