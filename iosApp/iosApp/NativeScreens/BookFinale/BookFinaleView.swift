import Shared
import SwiftUI

/// Shown when the last chapter of a book is read away from the book's page: its wide cover plays the finale.
struct BookFinaleView: View {
    let model: NativeScreenModel<BookFinaleViewModel, any BookFinaleUiState, any BookFinaleUiEvent>
    @State private var localization = NativeLocalization.current()
    @State private var bookName = ""
    #if os(iOS)
    @Environment(NativePresentation.self) private var presentation
    #endif

    var body: some View {
        let strings = BookFinaleText(localization: localization)
        let state = model.state as? BookFinaleUiStateLoaded
        frame(strings: strings) {
            BookFinaleContent(
                state: state,
                strings: strings,
                coverStrings: BookDetailsText(localization: localization, bookName: bookName, groupTitle: ""),
                onEvent: model.send
            )
        }
        .environment(\.locale, localization.locale)
        // Keyed by the language too, so the name follows an in-app language change.
        .task(id: state.map { [$0.bookId.name, localization.languageTag] }) {
            guard let id = state?.bookId else { return }
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let name = try? await NativeBookNames.shared.loadBookName(bookId: id) {
                bookName = name
            }
        }
        .followingAppLanguage($localization)
    }

    /// A Mac sheet takes its size from its content, which a scroll view doesn't report, and draws its own X.
    private func frame(strings: BookFinaleText, @ViewBuilder content: () -> some View) -> some View {
        #if os(iOS)
        NavigationStack {
            ScrollView(content: content)
                .scrollBounceBehavior(.basedOnSize)
                .onScrollGeometryChange(for: CGFloat.self) { geometry in
                    (geometry.contentSize.height + geometry.contentInsets.top).rounded(.up)
                } action: { _, height in
                    presentation.contentHeight = height
                }
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) { closeButton(strings) }
                }
        }
        #else
        VStack(alignment: .trailing, spacing: 0) {
            closeButton(strings)
                .buttonStyle(.borderless)
                .padding([.top, .horizontal], 16)
            content()
                .padding(.top, 12)
        }
        .frame(width: BookCoverGeometry.cardMaxWidth + 40)
        #endif
    }

    private func closeButton(_ strings: BookFinaleText) -> some View {
        SheetCloseButton(label: strings.text("close")) {
            model.send(BookFinaleUiEventOnDismiss.shared)
        }
    }
}

private struct BookFinaleContent: View {
    /// Nil while it loads, with the place of everything kept: the sheet opens at its final size.
    let state: BookFinaleUiStateLoaded?
    let strings: BookFinaleText
    /// The words of the book's page about its cover.
    let coverStrings: BookDetailsText
    let onEvent: (any BookFinaleUiEvent) -> Void

    @State private var isCoverUnreadable = false
    #if os(iOS)
    @Environment(\.verticalSizeClass) private var verticalSizeClass
    #endif

    /// An iPhone on its side: the cover stands beside the text.
    private var isShort: Bool {
        #if os(iOS)
        verticalSizeClass == .compact
        #else
        false
        #endif
    }

    var body: some View {
        let layout = isShort ? AnyLayout(HStackLayout(spacing: 24)) : AnyLayout(VStackLayout(spacing: 20))
        layout {
            cover
                .frame(maxWidth: BookCoverGeometry.cardMaxWidth)
            VStack(spacing: 20) {
                VStack(spacing: 6) {
                    Text(coverStrings.bookName.isEmpty ? " " : strings.title(bookName: coverStrings.bookName))
                        .font(.title2.bold())
                        .accessibilityAddTraits(.isHeader)
                        .accessibilityHidden(coverStrings.bookName.isEmpty)
                    passages
                }
                .multilineTextAlignment(.center)
                Button {
                    onEvent(BookFinaleUiEventOnContinueClick.shared)
                } label: {
                    WideButtonLabel(title: strings.text("continue"))
                }
                .sheetMainButtonStyle()
                .keyboardShortcut(.defaultAction)
            }
            .frame(maxWidth: BookCoverGeometry.cardMaxWidth)
        }
        .frame(maxWidth: .infinity)
        .padding(.horizontal, 20)
        .padding(.bottom, 20)
        .tellsFinaleNotDrawn(state?.isFinalePlaying == true && isCoverUnreadable) {
            onEvent(BookFinaleUiEventOnCoverFail.shared)
        }
    }

    @ViewBuilder
    private var cover: some View {
        if let state {
            let picture = picture(of: state)
            picture.card()
                .replaysFinale(
                    picture.canReplay(isFinalePlaying: state.isFinalePlaying)
                        ? { onEvent(BookFinaleUiEventOnCoverClick.shared) }
                        : nil,
                    isAnimated: picture.isAnimated,
                    label: coverStrings.text("replay_finale")
                )
        } else {
            RoundedRectangle(cornerRadius: BookCoverGeometry.cardCornerRadius, style: .continuous)
                .fill(.fill.tertiary)
                .aspectRatio(BookCoverGeometry.cardRatio, contentMode: .fit)
                .accessibilityHidden(true)
        }
    }

    /// The finale's own passage joins after its end: the shared state leaves it out until then.
    private var passages: some View {
        let line = coverStrings.coverPassagesLine(state?.coverPassages ?? [])
        return Text(line ?? " ")
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityHidden(line == nil)
    }

    private func picture(of state: BookFinaleUiStateLoaded) -> BookCoverPicture {
        BookCoverPicture(
            key: BookCoverPicture.key(of: state.bookId),
            state: state.cover,
            isAnimated: state.areCoverAnimationsEnabled,
            finale: BookCoverFinale(
                share: Double(state.initialReadShare),
                isStarted: state.isFinalePlaying,
                onEnd: { onEvent(BookFinaleUiEventOnFinaleEnd.shared) }
            ),
            onUnreadableChange: { isCoverUnreadable = $0 }
        )
    }
}
