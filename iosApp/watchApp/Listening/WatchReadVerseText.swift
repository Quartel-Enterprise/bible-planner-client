import SwiftUI
import UIKit

/// The verse being read, in up to three lines. A longer one moves by itself to keep the word being read in sight, and
/// with no word to follow the finger scrolls it.
struct WatchReadVerseText: View {
    let text: String
    let readRange: NSRange?
    let isWordHighlighted: Bool

    private static let visibleLines: CGFloat = 3

    @Environment(\.colorSchemeContrast) private var contrast
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var width: CGFloat = 0

    var body: some View {
        let height = min(textHeight(of: text), (font.lineHeight * Self.visibleLines).rounded(.up))
        Group {
            if readRange == nil {
                ScrollView { verse }
            } else {
                verse
                    .offset(y: -readOffset)
                    .animation(.default, value: readOffset)
                    .frame(height: height, alignment: .top)
                    .clipped()
            }
        }
        .frame(height: height, alignment: .top)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    private var verse: some View {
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
    private var readOffset: CGFloat {
        guard let readRange, readRange.upperBound <= (text as NSString).length else { return 0 }
        let readText = (text as NSString).substring(to: readRange.upperBound)
        let linesAbove = (textHeight(of: readText) / font.lineHeight).rounded() - 2
        let hiddenHeight = textHeight(of: text) - font.lineHeight * Self.visibleLines
        return max(0, min(linesAbove * font.lineHeight, hiddenHeight))
    }

    /// The same font measures the text and draws it, so both break the lines at the same words.
    private var font: UIFont {
        _ = dynamicTypeSize
        return UIFontMetrics(forTextStyle: .body)
            .scaledFont(for: UIFont(name: "Lora-Regular", size: 15) ?? .systemFont(ofSize: 15))
    }

    private func textHeight(of text: String) -> CGFloat {
        guard width > 0 else { return font.lineHeight }
        return (text as NSString).boundingRect(
            with: CGSize(width: width, height: .greatestFiniteMagnitude),
            options: [.usesLineFragmentOrigin, .usesFontLeading],
            attributes: [.font: font],
            context: nil
        ).height.rounded(.up)
    }
}
