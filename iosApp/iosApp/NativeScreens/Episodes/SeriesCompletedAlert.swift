import SwiftUI

/// The series' achievement as its alert shows it.
struct SeriesCelebration: Equatable {
    let bookName: String
    let episodeCount: Int
}

/// The series' achievement, shown once when every published episode was heard to the end, by the series and by the
/// player that saw its last episode end. It keeps its own copy, since the ViewModel stops offering it once it is
/// reported, and reports it only once the person dismissed it: one the system couldn't present (another sheet over the
/// screen, a pop in progress) stays pending and shows the next time instead of being used up. The button and the
/// alert's own closing both dismiss it, so the copy is cleared first and it reports once.
private struct SeriesCompletedAlert: ViewModifier {
    let toShow: SeriesCelebration?
    let strings: EpisodesText
    let onShown: (Int) -> Void

    @State private var celebration: SeriesCelebration?

    func body(content: Content) -> some View {
        content
            .onChange(of: toShow, initial: true) { _, toShow in
                guard let toShow, celebration == nil else { return }
                celebration = toShow
            }
            .alert(
                celebration.map { strings.format("series_completed_title", $0.bookName) } ?? "",
                isPresented: Binding(get: { celebration != nil }, set: { if !$0 { dismiss() } }),
                presenting: celebration
            ) { _ in
                Button(strings.text("series_completed_ok")) { dismiss() }
            } message: { shown in
                Text(strings.seriesCompletedMessage(episodeCount: shown.episodeCount))
            }
    }

    private func dismiss() {
        guard let shown = celebration else { return }
        celebration = nil
        onShown(shown.episodeCount)
    }
}

extension View {
    /// Shows `toShow` once, reporting its episode count through `onShown` when the person dismisses it.
    func seriesCompletedAlert(
        toShow: SeriesCelebration?,
        strings: EpisodesText,
        onShown: @escaping (Int) -> Void
    ) -> some View {
        modifier(SeriesCompletedAlert(toShow: toShow, strings: strings, onShown: onShown))
    }
}
