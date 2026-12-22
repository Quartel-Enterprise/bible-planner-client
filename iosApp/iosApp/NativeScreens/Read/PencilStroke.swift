import Shared
import SwiftUI

/// The stroke an Apple Pencil is making over the text, which marks the words it will highlight. Only the marks read it,
/// so a stroke draws nothing else again.
@Observable
final class PencilStroke {
    private static let fade: Animation = .easeOut(duration: 0.25)

    private(set) var phrase: PhraseSelection?
    /// Apart from `phrase`, which changes at every word, for what only waits for the stroke to end.
    private(set) var isActive = false
    @ObservationIgnored private var isDown = false
    @ObservationIgnored private var lastLift: TimeInterval = 0

    func mark(_ phrase: PhraseSelection) {
        if !isActive {
            isActive = true
        }
        if phrase != self.phrase {
            self.phrase = phrase
        }
    }

    /// The color comes a moment later, once it is saved, and the mark fades out over it.
    func lift() {
        withAnimation(Self.fade) { phrase = nil }
        isActive = false
    }

    func clear() {
        phrase = nil
        isActive = false
    }

    func touchDown() {
        isDown = true
    }

    func touchUp() {
        isDown = false
        lastLift = ProcessInfo.processInfo.systemUptime
    }

    /// Whether the Pencil was on the screen at any time since `start`: another touch then is the hand that holds it.
    func wasDown(since start: TimeInterval) -> Bool {
        isDown || lastLift >= start
    }
}

/// The words of a verse under the Pencil's stroke, in the selection's tint: the shared state doesn't say which color
/// the stroke will leave.
struct PencilStrokeMark: View {
    let stroke: PencilStroke
    let chapter: ChapterRef
    let verseNumber: Int32
    let text: String
    let layout: Text.Layout

    var body: some View {
        ZStack {
            if let words {
                let rects = VerseTextLayout(layout, text: text).rects(of: words)
                Path { path in path.addRects(rects) }
                    .fill(ReadPhraseStyle.selectionTint)
                    .transition(.opacity)
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private var words: Range<Int>? {
        guard let phrase = stroke.phrase, phrase.chapter == chapter,
              let words = phrase.findWordsInVerse(verseNumber: verseNumber, text: text)
        else { return nil }
        return Int(words.start.int32Value) ..< Int(words.endInclusive.int32Value) + 1
    }
}
