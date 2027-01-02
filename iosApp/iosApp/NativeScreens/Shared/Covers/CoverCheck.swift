import SwiftUI

/// The mark on the cover of a book whose chapters were all read. What the page says of the progress is what VoiceOver reads.
struct CoverCheck: View {
    let font: Font
    let padding: CGFloat

    var body: some View {
        Image(systemName: "checkmark.circle.fill")
            .symbolRenderingMode(.palette)
            .foregroundStyle(.white, Color.accentColor)
            .font(font)
            .padding(padding)
            .accessibilityHidden(true)
            .transition(.scale.combined(with: .opacity))
    }
}
