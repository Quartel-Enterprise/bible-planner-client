import Shared
import SwiftUI

/// The reading ruler's controls on a wide reader, floating at the bottom of the reading pane: a stepper for the
/// band's height on one glass capsule and the way out of the ruler on its own beside it. Neutral on purpose, so the
/// read button stays the reader's one filled control.
struct ReadingRulerBar: View {
    #if os(macOS)
    private static let size: CGFloat = 32
    private static let font = Font.system(size: 13, weight: .medium)
    private static let symbolFont = Font.system(size: 12, weight: .semibold)
    private static let labelMinWidth: CGFloat = 54
    #else
    private static let size: CGFloat = 48
    private static let font = Font.system(size: 15, weight: .medium)
    private static let symbolFont = Font.system(size: 16, weight: .semibold)
    private static let labelMinWidth: CGFloat = 64
    #endif
    private static var lineRange: ClosedRange<Int> {
        let limits = NativeReaderAppearanceLimits.shared
        return Int(limits.minRulerLines) ... Int(limits.maxRulerLines)
    }

    let lines: Int
    let strings: ReadText
    /// Steps the band's height by one line, down (-1) or up (1): the ViewModel counts from the saved height.
    let onLinesStep: (Int) -> Void
    let onDismiss: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            HStack(spacing: 2) {
                symbolButton(
                    "minus",
                    label: strings.text("ruler_decrease_height"),
                    isEnabled: lines > Self.lineRange.lowerBound
                ) {
                    onLinesStep(-1)
                }
                Text(ReaderAppearanceText(localization: strings.localization).rulerLines(lines))
                    .font(Self.font)
                    .monospacedDigit()
                    .lineLimit(1)
                    .frame(minWidth: Self.labelMinWidth)
                symbolButton(
                    "plus",
                    label: strings.text("ruler_increase_height"),
                    isEnabled: lines < Self.lineRange.upperBound
                ) {
                    onLinesStep(1)
                }
            }
            .padding(.horizontal, 2)
            .frame(height: Self.size)
            .glassControlGroup()
            .accessibilityElement(children: .contain)
            .accessibilityLabel(strings.text("ruler_height"))
            symbolButton("xmark", label: strings.text("dismiss_ruler"), isEnabled: true, action: onDismiss)
                .frame(width: Self.size, height: Self.size)
                .glassControlGroup()
        }
        .foregroundStyle(.primary)
    }

    /// A plain button doesn't dim its label when disabled, so the end of the range shows in the tertiary color.
    private func symbolButton(
        _ systemName: String,
        label: String,
        isEnabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(Self.symbolFont)
                .foregroundStyle(isEnabled ? .primary : .tertiary)
                .frame(width: Self.size - 4, height: Self.size - 4)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .accessibilityLabel(label)
    }
}
