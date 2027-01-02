import Shared

/// The label of a plan day's reading, as the day's sheet and the reader's banner name it.
enum DayReadingLabel {
    /// The day's reading label from the shared resources, also for the reader's banner. Runs on the main actor, which
    /// Kotlin suspend functions called from Swift require.
    @MainActor
    static func loadReadingLabel(_ state: DayReadingCompleteUiStateLoaded, logTag: String) async -> String {
        do {
            return try await NativeBookNames.shared.loadReadingLabel(passages: state.passages)
        } catch {
            dlog("Failed to load the day's reading label: \(error)", tag: logTag)
            // The study button still shows, with the books by id, as the label reads without their names.
            return fallbackReadingLabel(state)
        }
    }

    /// The label the shared one would build, with each book's id in place of its localized name ("GEN 1-3, MRK 1").
    private static func fallbackReadingLabel(_ state: DayReadingCompleteUiStateLoaded) -> String {
        state.passages.map { passage -> String in
            guard let ranges = passage.chapterRanges, !ranges.isEmpty else { return passage.bookId.name }
            return "\(passage.bookId.name) \(ranges)"
        }
        .joined(separator: ", ")
    }

    /// The passages by book and chapters, which a read state changing inside them keeps.
    static func passageKeys(_ state: DayReadingCompleteUiStateLoaded) -> [String] {
        state.passages.map { "\($0.bookId.name) \($0.chapterRanges ?? "")" }
    }
}
