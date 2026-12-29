import Observation
import SwiftUI

/// Tells a copy for a moment, on screen and to VoiceOver. Kept by a screen's model and not by its view, which a resize
/// or a sheet that comes back rebuilds, so an older copy isn't told again.
@Observable
final class CopiedNoticeModel {
    /// What the notice says while it shows; nil once it is gone.
    private(set) var shownText: String?

    @ObservationIgnored private let duration: Duration = .seconds(2)
    @ObservationIgnored private var hiding: Task<Void, Never>?

    func show(_ text: String) {
        AccessibilityNotification.Announcement(text).post()
        withAnimation { shownText = text }
        // A new copy shows the notice for its own full duration.
        hiding?.cancel()
        hiding = Task { @MainActor [weak self, duration] in
            try? await Task.sleep(for: duration)
            guard !Task.isCancelled else { return }
            withAnimation { self?.shownText = nil }
        }
    }

    func clear() {
        hiding?.cancel()
    }
}

extension View {
    /// The notice of a copy over the bottom of the screen that made it.
    func copiedNotice(_ model: CopiedNoticeModel) -> some View {
        overlay(alignment: .bottom) {
            if let text = model.shownText {
                CopiedNotice(text: text)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
    }
}

private struct CopiedNotice: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "checkmark.circle.fill")
            .font(.subheadline.weight(.medium))
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(.regularMaterial, in: Capsule())
            .padding(.bottom, 16)
            .accessibilityHidden(true)
    }
}
