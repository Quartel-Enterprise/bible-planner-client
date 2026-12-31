import Shared

/// Maps the book details state to text in the in-app language. Book names, group titles and synopses come from the
/// shared Compose resources through `NativeBookNames`.
struct BookDetailsText: Equatable, LocalizedStringTable {
    static let table = "BookDetails"

    let localization: NativeLocalization
    /// The book's name, empty until it loads.
    let bookName: String
    /// The book's group title, empty until it loads.
    let groupTitle: String

    func readCount(read: Int32, total: Int32) -> String {
        format("read_count", Int(read), Int(total))
    }

    /// Beside the cover, where the count is a line of text and not a card's figure.
    func coverReadCount(read: Int32, total: Int32) -> String {
        format("cover_read_count", Int(read), Int(total))
    }

    // MARK: The cover's passages

    /// A piece of the passages' sentence that stays on one line: words, or a passage that opens the reader.
    struct PassagePiece: Identifiable {
        let id: Int
        let text: String
        /// Nil for the words around the passages.
        let reference: String?
        /// What the sentence has right after the passage, without a space.
        let punctuation: String
    }

    /// Whether the passages' sentence shows: the sentence needs the book's name, which loads a moment after the book,
    /// and there is one only for up to `maxCoverPassages` of them.
    func showsCoverPassages(_ references: [String]) -> Bool {
        !bookName.isEmpty && (1 ... Self.maxCoverPassages).contains(references.count)
    }

    /// "Inspired by Ruth 3:15–17 and 4:17–22" in its pieces. Empty for more passages than there are sentences for.
    func coverPassages(_ references: [String]) -> [PassagePiece] {
        guard (1 ... Self.maxCoverPassages).contains(references.count) else { return [] }
        var pieces: [PassagePiece] = []
        var words: [Substring] = []
        func add(_ text: String, reference: String? = nil, punctuation: String = "") {
            pieces.append(PassagePiece(id: pieces.count, text: text, reference: reference, punctuation: punctuation))
        }
        let placeholders = references.indices.map { "%\($0 + 1)$@" }
        for word in text("cover_passages_\(references.count)").split(separator: " ") {
            guard let index = placeholders.firstIndex(where: { word.hasPrefix($0) }) else {
                words.append(word)
                continue
            }
            if !words.isEmpty { add(words.joined(separator: " ")) }
            words = []
            // The first passage names the book, for all of them.
            add(
                index == 0 ? passageName(references[index]) : references[index],
                reference: references[index],
                punctuation: String(word.dropFirst(placeholders[index].count))
            )
        }
        if !words.isEmpty { add(words.joined(separator: " ")) }
        return pieces
    }

    /// The same sentence as plain text. Nil where it doesn't show.
    func coverPassagesLine(_ references: [String]) -> String? {
        guard showsCoverPassages(references) else { return nil }
        return coverPassages(references).map { $0.text + $0.punctuation }.joined(separator: " ")
    }

    func passageName(_ reference: String) -> String {
        "\(bookName) \(reference)"
    }

    private static let maxCoverPassages = 3

    func toggleAllTitle(areAllChaptersRead: Bool) -> String {
        areAllChaptersRead ? text("mark_all_as_unread") : text("mark_all_as_read")
    }

    /// What unmarking every chapter undoes, said before it does. Without the book's name while it hasn't loaded.
    func unmarkAllMessage(chapters: Int32) -> String {
        if bookName.isEmpty {
            return format("unmark_all_message_unnamed", Int(chapters))
        }
        return format("unmark_all_message", Int(chapters), bookName)
    }
}
