import SwiftUI

/// Reports what the AI wrote, under its text, and says so once it was reported. Quiet, since it follows every text the
/// AI writes and few of them are ever reported.
struct AiReportButton: View, Equatable {
    let isReported: Bool
    let strings: ReportText
    /// Alone under a study; in a chat bubble the bubble already holds it.
    var isOutlined = false
    let action: () -> Void

    /// Without the action, a new closure each time: a chat bubble holds this button, and would be drawn again with every
    /// word of an answer that streams below it.
    static func == (lhs: AiReportButton, rhs: AiReportButton) -> Bool {
        lhs.isReported == rhs.isReported && lhs.strings == rhs.strings && lhs.isOutlined == rhs.isOutlined
    }

    var body: some View {
        Group {
            if isOutlined {
                button
                    .buttonStyle(.bordered)
                    .buttonBorderShape(.capsule)
            } else {
                button
                    .buttonStyle(.borderless)
            }
        }
        // The words say what the button does; the accent is for the screen's main action.
        .tint(.secondary)
        .disabled(isReported)
    }

    private var button: some View {
        Button(action: action) {
            Label(
                strings.text(isReported ? "reported" : "report"),
                systemImage: isReported ? "checkmark" : "flag"
            )
            .font(.subheadline.weight(.medium))
        }
    }
}
