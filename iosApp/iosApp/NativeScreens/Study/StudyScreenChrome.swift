import Shared
import SwiftUI

/// The frame both studies share: the study's skeleton until the first state, the grouped background, and a navigation
/// bar with back and a title over the study's reference.
struct StudyScreenChrome<Content: View>: View {
    let isLoaded: Bool
    let skeleton: StudySkeletonKind
    let loadingLabel: String
    let title: String
    let subtitle: String?
    let backLabel: String
    let locale: Locale
    @ViewBuilder let content: () -> Content
    /// Missing where the study is hosted outside `SwiftUIStudyScreen`, which always shows the bar.
    @Environment(StudyBarVisibility.self) private var bar: StudyBarVisibility?
    /// Puts the title over the first column where a fold would run through it.
    @State private var titlePlacement: FoldTitlePlacement?

    var body: some View {
        #if os(macOS)
        // The study never fills the window's toolbar on the Mac (`SwiftUIStudyScreen`): alone in the window it draws
        // its own header with back and the title, and beside the reader it leaves the bar to it.
        VStack(spacing: 0) {
            if bar?.isHidden != true {
                header
                Divider()
            }
            framedContent
        }
        .environment(\.locale, locale)
        #else
        framedContent
            .readsFoldTitle($titlePlacement, side: .leading)
            .inlineNavigationTitle()
            .toolbar {
                if bar?.isHidden != true {
                    barItems
                }
            }
            .environment(\.locale, locale)
        #endif
    }

    private var framedContent: some View {
        Group {
            if isLoaded {
                content()
            } else {
                StudySkeleton(kind: skeleton, label: loadingLabel)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color(uiColor: .systemGroupedBackground))
    }

    #if os(macOS)
    private var header: some View {
        HStack(spacing: 12) {
            Button {
                NativeNavigator.shared.navigateBack()
            } label: {
                Image(systemName: "chevron.backward")
                    .frame(width: 28, height: 28)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.borderless)
            .accessibilityLabel(backLabel)
            VStack(alignment: .leading, spacing: 0) {
                Text(title)
                    .font(.headline)
                if let subtitle {
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .accessibilityElement(children: .combine)
            .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
    }
    #else
    @ToolbarContentBuilder
    private var barItems: some ToolbarContent {
        ToolbarItem(placement: .leadingBar) {
            Button {
                NativeNavigator.shared.navigateBack()
            } label: {
                Image(systemName: "chevron.backward")
            }
            .accessibilityLabel(backLabel)
        }
        ToolbarItem(placement: .principal) {
            VStack(spacing: 0) {
                Text(title)
                    .font(.headline)
                if let subtitle {
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .accessibilityElement(children: .combine)
            .accessibilityAddTraits(.isHeader)
            .foldTitle(titlePlacement)
        }
    }
    #endif
}
