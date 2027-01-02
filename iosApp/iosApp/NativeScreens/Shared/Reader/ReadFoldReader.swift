#if os(iOS)
import SwiftUI
import UIKit

/// Keeps `fold` on where the fold of an open iPhone Duo crosses the view this is behind, nil where none does.
struct ReadFoldReader: UIViewRepresentable {
    @Binding var fold: CGRect?

    func makeUIView(context _: Context) -> FoldView {
        FoldView()
    }

    func updateUIView(_ view: FoldView, context _: Context) {
        view.onChange = { fold = $0 }
    }

    final class FoldView: UIView {
        var onChange: ((CGRect?) -> Void)?
        private var reported: CGRect?

        init() {
            super.init(frame: .zero)
            isUserInteractionEnabled = false
        }

        @available(*, unavailable)
        required init?(coder: NSCoder) {
            fatalError("init(coder:) is not supported")
        }

        override func layoutSubviews() {
            super.layoutSubviews()
            let fold = verticalFoldFrame
            guard fold != reported else { return }
            reported = fold
            // After the layout pass, since changing SwiftUI state during it is not allowed.
            DispatchQueue.main.async { [weak self] in self?.onChange?(fold) }
        }
    }
}
#endif
