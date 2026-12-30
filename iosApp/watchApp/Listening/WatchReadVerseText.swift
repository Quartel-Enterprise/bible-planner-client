import SwiftUI
import UIKit

/// The verse being read, in up to three lines. A longer one moves by itself to keep the word being read in sight, and
/// with no word to follow the finger scrolls it.
struct WatchReadVerseText: View {
    let text: String
    let readRange: NSRange?
    let isWordHighlighted: Bool
    /// The finger stopped scrolling the verse, which takes the crown from the volume.
    let onScrollEnd: () -> Void

    private static let visibleLines: CGFloat = 3

    @Environment(\.colorSchemeContrast) private var contrast
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var width: CGFloat = 0
    @State private var lastRead: LastRead?

    private struct LastRead: Equatable {
        let text: String
        let range: NSRange
    }

    var body: some View {
        // Measured once per word read: each measure lays the whole verse out again.
        let font = self.font
        let fullHeight = textHeight(of: text, font: font)
        let height = min(fullHeight, (font.lineHeight * Self.visibleLines).rounded(.up))
        let offset = followedRange.map { readOffset(of: $0, font: font, fullHeight: fullHeight) }
        Group {
            if let offset {
                verse(font: font)
                    .offset(y: -offset)
                    .animation(.default, value: offset)
            } else {
                // A verse that fits leaves the drag to the player's own scroll, which very large text needs.
                ScrollView { verse(font: font) }
                    .scrollBounceBehavior(.basedOnSize)
                    .onScrollEnd(onScrollEnd)
            }
        }
        .frame(height: height, alignment: .top)
        .clipped()
        .onChange(of: readRange, initial: true) { _, range in
            if let range { lastRead = LastRead(text: text, range: range) }
        }
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    /// No word is being read in the pause after a verse's last one, and the text stays where that one was.
    private var followedRange: NSRange? {
        readRange ?? lastRead.flatMap { $0.text == text ? $0.range : nil }
    }

    private func verse(font: UIFont) -> some View {
        Text(attributedText)
            .font(Font(font))
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var attributedText: AttributedString {
        var result = AttributedString(text)
        if isWordHighlighted, let readRange,
           let range = Range(readRange, in: text),
           let highlighted = Range(range, in: result) {
            result[highlighted].backgroundColor = .accentColor
            // The accent color is lighter with the system's increased contrast, too light for white text.
            result[highlighted].foregroundColor = contrast == .increased ? .black : .white
        }
        return result
    }

    /// One line of what was already read stays above, so the eye keeps its place.
    private func readOffset(of range: NSRange, font: UIFont, fullHeight: CGFloat) -> CGFloat {
        guard range.upperBound <= (text as NSString).length else { return 0 }
        let readText = (text as NSString).substring(to: range.upperBound)
        let linesAbove = (textHeight(of: readText, font: font) / font.lineHeight).rounded() - 2
        let hiddenHeight = fullHeight - font.lineHeight * Self.visibleLines
        return max(0, min(linesAbove * font.lineHeight, hiddenHeight))
    }

    /// The same font measures the text and draws it, so both break the lines at the same words.
    private var font: UIFont {
        _ = dynamicTypeSize
        return UIFontMetrics(forTextStyle: .body)
            .scaledFont(for: UIFont(name: "Lora-Regular", size: 15) ?? .systemFont(ofSize: 15))
    }

    private func textHeight(of text: String, font: UIFont) -> CGFloat {
        guard width > 0 else { return font.lineHeight }
        return (text as NSString).boundingRect(
            with: CGSize(width: width, height: .greatestFiniteMagnitude),
            options: [.usesLineFragmentOrigin, .usesFontLeading],
            attributes: [.font: font],
            context: nil
        ).height.rounded(.up)
    }
}
