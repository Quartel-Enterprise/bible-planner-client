import Shared
import SwiftUI

/// The Privacy Policy or the Terms of Service, drawn from the blocks the shared code reads the site's Markdown into, in
/// one column centered in a wide window.
struct LegalDocumentView: View {
    /// The first line's id, for a scroll back to the top; the blocks' ids are their indexes.
    private static let topId = "top"
    private static let maxTextWidth: CGFloat = 640

    let model: LegalDocumentScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = LegalStrings(localization: localization)
        content(strings)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color(uiColor: .systemGroupedBackground))
            .pageBar { bar in
                bar
                    .navigationTitle(strings.title(model.page))
                    .inlineNavigationTitle()
                    .toolbar {
                        ToolbarItem(placement: .leadingBar) {
                            Button {
                                model.send(LegalDocumentUiEventOnBackClicked.shared)
                            } label: {
                                Image(systemName: "chevron.backward")
                            }
                            .accessibilityLabel(strings.text("back"))
                        }
                    }
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func content(_ strings: LegalStrings) -> some View {
        if let document = model.state?.document {
            documentText(document, strings: strings)
        } else if model.state?.showsLoadFailed == true {
            ContentUnavailableView {
                Label(strings.text("load_failed_title"), systemImage: "wifi.exclamationmark")
            } description: {
                Text(strings.text("load_failed_body"))
            } actions: {
                Button(strings.text("retry")) {
                    model.send(LegalDocumentUiEventOnRetryClicked.shared)
                }
                .buttonStyle(.borderedProminent)
            }
        } else {
            SkeletonPage(label: strings.text("loading"), maxWidth: Self.maxTextWidth, spacing: 12) {
                SkeletonBlock(height: 14)
                    .padding(.trailing, 160)
                ForEach(0 ..< 3, id: \.self) { _ in
                    SkeletonBlock(height: 22)
                        .padding(.trailing, 100)
                        .padding(.top, 12)
                    ForEach(0 ..< 4, id: \.self) { _ in
                        SkeletonBlock(height: 14)
                    }
                    SkeletonBlock(height: 14)
                        .padding(.trailing, 80)
                }
            }
        }
    }

    private func documentText(_ document: LegalDocument, strings: LegalStrings) -> some View {
        ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text(strings.lastUpdated(document.updated))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .id(Self.topId)
                    ForEach(Array(document.blocks.enumerated()), id: \.offset) { index, block in
                        LegalBlockView(block: block)
                            .id(index)
                    }
                }
                .textSelection(.enabled)
                .padding(.horizontal, 20)
                .padding(.vertical, 16)
                .frame(maxWidth: Self.maxTextWidth, alignment: .leading)
                .frame(maxWidth: .infinity)
            }
            // Once: a newer text taking the saved one's place, and coming back to this screen, both stay where the
            // reader is.
            .onChange(of: model.state?.focusedBlockIndex?.intValue, initial: true) { _, index in
                guard let index, !model.didFocus else { return }
                model.didFocus = true
                proxy.scrollTo(index, anchor: .top)
            }
            .onChange(of: model.sectionScroll) { _, scroll in
                guard let scroll else { return }
                withAnimation {
                    if let blockIndex = scroll.blockIndex {
                        proxy.scrollTo(blockIndex, anchor: .top)
                    } else {
                        proxy.scrollTo(Self.topId, anchor: .top)
                    }
                }
            }
        }
        .environment(\.openURL, OpenURLAction { url in
            model.send(LegalDocumentUiEventOnLinkClicked(link: LegalLinkAddress.link(of: url)))
            return .handled
        })
    }
}
