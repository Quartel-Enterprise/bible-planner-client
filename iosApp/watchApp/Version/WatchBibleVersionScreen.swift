import SwiftUI
import WatchShared

/// The Bible versions by language. A pick closes the screen, back to the reader, which gets its chapter in the new one.
struct WatchBibleVersionScreen: View {
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createBibleVersion() },
            onAction: { (action: any WatchBibleVersionUiAction) in
                if action is WatchBibleVersionUiActionClose { onClose() }
            }
        ) { uiState, presenter in
            content(uiState, onEvent: presenter.onEvent)
        }
        .navigationTitle {
            Text(WatchText.text("bible_version"))
                .foregroundStyle(.tint)
        }
    }

    @ViewBuilder private func content(
        _ uiState: any WatchBibleVersionUiState,
        onEvent: @escaping (any WatchBibleVersionUiEvent) -> Void
    ) -> some View {
        switch uiState {
        case let state as WatchBibleVersionUiStateLoaded: WatchBibleVersionList(state: state, onEvent: onEvent)
        case is WatchBibleVersionUiStateNoConnection:
            unavailable(symbol: "wifi.slash", title: "no_connection_title", note: "versions_no_connection_note", onEvent: onEvent)
        case is WatchBibleVersionUiStateFailed:
            unavailable(symbol: "exclamationmark.circle", title: "versions_failed_title", note: "connect_failed_note", onEvent: onEvent)
        default: ProgressView()
        }
    }

    private func unavailable(
        symbol: String,
        title: String,
        note: String,
        onEvent: @escaping (any WatchBibleVersionUiEvent) -> Void
    ) -> some View {
        WatchMessagePage(
            symbol: symbol,
            title: WatchText.text(title),
            note: WatchText.text(note),
            buttonText: WatchText.text("try_again"),
            onButtonClick: { onEvent(WatchBibleVersionUiEventOnRetryClick.shared) }
        )
    }
}

private struct WatchBibleVersionList: View {
    let state: WatchBibleVersionUiStateLoaded
    let onEvent: (any WatchBibleVersionUiEvent) -> Void

    var body: some View {
        List {
            // Above the versions, since picking one closes the screen.
            Toggle(isOn: Binding(
                get: { state.isSyncEnabled },
                set: { onEvent(WatchBibleVersionUiEventOnSyncToggle(isNewValueOn: $0)) }
            )) {
                Text(WatchText.text("versions_sync_title"))
                Text(WatchText.text(state.isSyncEnabled ? "versions_sync_on" : "versions_sync_off"))
                    .font(.footnote)
            }
            ForEach(state.groups, id: \.language) { group in
                Section(WatchText.languageName(group.language)) {
                    ForEach(group.versions, id: \.id) { version in
                        versionRow(version)
                    }
                }
            }
        }
    }

    private func versionRow(_ version: WatchBibleVersionModel) -> some View {
        Button {
            onEvent(WatchBibleVersionUiEventOnVersionClick(versionId: version.id))
        } label: {
            HStack(spacing: 6) {
                VStack(alignment: .leading) {
                    Text(version.id)
                    Text(version.name)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if version.isSelected {
                    Image(systemName: "checkmark")
                        .foregroundStyle(.tint)
                        .accessibilityHidden(true)
                }
            }
        }
        .accessibilityAddTraits(version.isSelected ? .isSelected : [])
    }
}
