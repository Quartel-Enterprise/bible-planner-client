import SwiftUI

extension View {
    /// Reports in `isTruncated` whether `text`, set in `font`, needs more room than this line-limited text has: the
    /// whole text fits in the limited height only when nothing is hidden. Measured while the limit is on, so a
    /// "Show more" toggle shows when `isTruncated` or the text is expanded.
    func lineLimitTruncation(text: String, font: Font, isTruncated: Binding<Bool>) -> some View {
        background(
            ViewThatFits(in: .vertical) {
                Text(text)
                    .font(font)
                    .fixedSize(horizontal: false, vertical: true)
                    .hidden()
                    .onAppear { isTruncated.wrappedValue = false }
                Color.clear
                    .onAppear { isTruncated.wrappedValue = true }
            }
        )
    }
}
