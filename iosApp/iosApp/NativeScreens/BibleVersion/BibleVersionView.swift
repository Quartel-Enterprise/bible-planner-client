import Observation
import Shared
import SwiftUI

/// Keeps the Bible version ViewModel for the screen's lifetime and follows its state.
@Observable
final class BibleVersionScreenModel {
    private(set) var state: BibleVersionsUiState? = nil

    @ObservationIgnored private let connection = ViewModelConnection<BibleVersionViewModel> {
        try NativeViewModels.shared.createBibleVersion()
    }

    init() {
        connection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.state = state }]
        }
    }

    func send(_ event: BibleVersionUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The back arrow and the X: the ViewModel's dismissal, or, when Koin couldn't build it, the route's own pop.
    func dismiss() {
        connection.send(orLeave: BibleVersionSelectorRoute.shared) { viewModel in
            viewModel.onEvent(event: BibleVersionUiEventOnDismiss.shared)
        }
    }

    var hasViewModel: Bool {
        connection.hasViewModel
    }

    func clear() {
        connection.clear()
    }
}

/// The Bible versions: every version by language, to download, pause, update or delete it and to pick the default
/// one, with a search by name or abbreviation and filters by language and by download. A page on narrow windows and a
/// dialog over the screen below on wide ones.
struct BibleVersionView: View {
    let model: BibleVersionScreenModel
    /// Over the screen below on a wide window, where it closes with an X instead of going back.
    let isDialog: Bool
    @State private var localization = NativeLocalization.current()
    /// What the search field shows; the ViewModel follows it, so typing never waits for a state.
    @State private var searchText = ""
    /// The queries sent and not yet come back as state. An echo can arrive after newer typing, so it is skipped
    /// instead of overwriting the field; any other query the ViewModel holds ("Clear filters") replaces the text.
    @State private var sentQueries: [String] = []

    private var success: BibleVersionsUiStateSuccess? {
        model.state as? BibleVersionsUiStateSuccess
    }

    var body: some View {
        let strings = BibleVersionText(localization: localization)
        chrome(strings: strings)
            .onChange(of: searchText) { _, query in
                // A query the ViewModel already holds came from it ("Clear filters"), not from typing.
                guard query != (sentQueries.last ?? success?.searchQuery ?? "") else { return }
                sentQueries.append(query)
                model.send(BibleVersionUiEventOnSearchQueryChange(query: query))
            }
            .onChange(of: success?.searchQuery ?? "", initial: true) { _, query in
                // The latest query sent coming back makes every earlier echo obsolete.
                if query == sentQueries.last {
                    sentQueries.removeAll()
                    return
                }
                if let echoIndex = sentQueries.firstIndex(of: query) {
                    sentQueries.removeFirst(echoIndex + 1)
                    return
                }
                sentQueries.removeAll()
                if query != searchText { searchText = query }
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }

    @ViewBuilder
    private func chrome(strings: BibleVersionText) -> some View {
        if isDialog {
            dialog(strings: strings)
        } else {
            list(strings: strings)
                .pageBar { bar in
                    bar
                        .navigationTitle(strings.text("title"))
                        .inlineNavigationTitle()
                        .searchable(text: $searchText, prompt: Text(strings.text("search")))
                        .toolbar {
                            ToolbarItem(placement: .leadingBar) {
                                Button {
                                    model.dismiss()
                                } label: {
                                    Image(systemName: "chevron.backward")
                                }
                                .accessibilityLabel(strings.text("back"))
                            }
                            ToolbarItem(placement: .trailingBar) {
                                filterMenu(strings: strings)
                            }
                        }
                }
        }
    }

    @ViewBuilder
    private func dialog(strings: BibleVersionText) -> some View {
        #if os(iOS)
        NavigationStack {
            list(strings: strings)
                .navigationTitle(strings.text("title"))
                .inlineNavigationTitle()
                .searchable(
                    text: $searchText,
                    placement: .navigationBarDrawer(displayMode: .always),
                    prompt: Text(strings.text("search"))
                )
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        SheetCloseButton(label: strings.text("close")) {
                            model.dismiss()
                        }
                    }
                    ToolbarItem(placement: .trailingBar) {
                        filterMenu(strings: strings)
                    }
                }
        }
        #else
        // A Mac sheet puts its toolbar items at the bottom, so the dialog draws its own header with the X on top.
        VStack(spacing: 0) {
            HStack(spacing: 8) {
                Text(strings.text("title"))
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                Spacer()
                filterMenu(strings: strings)
                    .menuStyle(.borderlessButton)
                    .fixedSize()
                // No default-action shortcut: Return in the search field below would close the dialog.
                SheetCloseButton(label: strings.text("close")) {
                    model.dismiss()
                }
                .buttonStyle(.borderless)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            TextField(strings.text("search"), text: $searchText, prompt: Text(strings.text("search")))
                .textFieldStyle(.roundedBorder)
                .padding(.horizontal, 16)
                .padding(.bottom, 10)
            Divider()
            list(strings: strings)
                .frame(maxHeight: .infinity, alignment: .top)
        }
        .formStyle(.grouped)
        #endif
    }

    private func list(strings: BibleVersionText) -> some View {
        List {
            content(strings: strings)
        }
    }

    @ViewBuilder
    private func content(strings: BibleVersionText) -> some View {
        if let success {
            if success.hasNoResults {
                noResults(success: success, strings: strings)
            } else {
                if let correction = success.searchCorrection {
                    Section {
                        SearchCorrectionView(
                            correction: correction,
                            strings: SearchText(localization: localization)
                        ) { suggestion in
                            model.send(BibleVersionUiEventOnSearchSuggestionClick(suggestion: suggestion))
                        }
                    }
                }
                Section {
                    Text(strings.text("description"))
                        .foregroundStyle(.secondary)
                }
                let preferences = PreferencesText(localization: localization)
                let syncDescription = Text(strings.text("sync_description"))
                Section {
                    SyncAcrossDevicesToggle(
                        title: preferences.text("sync_title"),
                        isOn: success.isSyncEnabled,
                        isLoggedIn: success.isLoggedIn,
                        onToggle: { model.send(BibleVersionUiEventSyncToggleClicked(isNewValueOn: $0)) },
                        onBlockedTap: { model.send(BibleVersionUiEventSyncToggleBlockedClicked.shared) }
                    )
                    #if os(macOS)
                    // A row, since a Mac list cuts a footer to one line.
                    syncDescription
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    #endif
                } footer: {
                    #if os(iOS)
                    syncDescription
                    #endif
                }
                ForEach(success.groups, id: \.language) { group in
                    Section(preferences.languageName(group.language)) {
                        ForEach(group.versions, id: \.version.id) { bible in
                            BibleVersionRow(bible: bible, strings: strings, onEvent: model.send)
                        }
                    }
                }
            }
        } else if let failed = model.state as? BibleVersionsUiStateError {
            Section {
                if let cause = failed.cause {
                    ConnectionFailureView(cause: cause, subject: \.versions) {
                        model.send(BibleVersionUiEventTryToDownloadBibleVersionsAgain.shared)
                    }
                    .frame(minHeight: 480)
                } else {
                    Text(strings.text("load_error"))
                    Button(strings.text("try_again")) {
                        model.send(BibleVersionUiEventTryToDownloadBibleVersionsAgain.shared)
                    }
                }
            }
        } else {
            Section {
                ProgressView()
                    .frame(maxWidth: .infinity)
            }
        }
    }

    private func noResults(success: BibleVersionsUiStateSuccess, strings: BibleVersionText) -> some View {
        let query = success.searchQuery.trimmingCharacters(in: .whitespaces)
        return ContentUnavailableView {
            Label(strings.text("no_results_title"), systemImage: "magnifyingglass")
        } description: {
            Text(query.isEmpty ? strings.text("no_results_filters") : strings.format("no_results_query", query))
        } actions: {
            Button(strings.text("clear_filters")) {
                model.send(BibleVersionUiEventOnClearFiltersClick.shared)
            }
        }
        .listRowBackground(Color.clear)
    }

    /// The shared filter menu: the downloaded toggle, then the languages, which exclude each other; the bar's symbol
    /// fills while a filter hides versions.
    private func filterMenu(strings: BibleVersionText) -> some View {
        let options = success?.filterOptions ?? []
        let types = options.map(\.type)
        let selected = Set(options.filter(\.isSelected).map(\.type))
        let languageNames = PreferencesText(localization: localization)
        let onToggle: (BibleVersionFilterType) -> Void = { type in
            model.send(BibleVersionUiEventOnToggleFilter(filterType: type))
        }
        // The options come in the menu's order, grouped as the shared state says: Downloaded, then the languages.
        let groups = BibleVersionFilterGroup.entries.map { group in
            (group: group, types: types.filter { $0.group == group })
        }.filter { !$0.types.isEmpty }
        return Menu {
            ForEach(groups, id: \.group) { entry in
                ListFilterSection(
                    title: entry.group == .language ? strings.text("filter_language") : nil,
                    options: entry.types,
                    isSelected: selected.contains,
                    label: { type in
                        if let language = (type as? BibleVersionFilterType.ByLanguage)?.language {
                            return Label(languageNames.languageName(language), systemImage: "character.bubble")
                        }
                        return Label(strings.text("filter_downloaded"), systemImage: "arrow.down.circle")
                    },
                    onToggle: onToggle
                )
            }
        } label: {
            Label(strings.text("filter"), systemImage: BarSymbol.filter(isActive: success?.isFiltering == true))
        }
        .disabled(success == nil)
    }
}

/// One version: a tap makes it the default, and the buttons at the end act on its download.
private struct BibleVersionRow: View {
    let bible: BibleModel
    let strings: BibleVersionText
    let onEvent: (BibleVersionUiEvent) -> Void

    var body: some View {
        let id = bible.version.id
        let download = BibleDownloadKind(bible.downloadStatus)
        HStack(spacing: 12) {
            Button {
                onEvent(BibleVersionUiEventOnSelect(id: id))
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: bible.isSelected ? "checkmark.circle.fill" : "circle")
                        .foregroundStyle(bible.isSelected ? Color.accentColor : Color.secondary)
                        .font(.title3)
                        .accessibilityHidden(true)
                    BibleVersionAbbreviation(versionId: id, isSelected: bible.isSelected)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(bible.version.name)
                            .fontWeight(bible.isSelected ? .semibold : .regular)
                        Text(strings.status(
                            download,
                            hasPendingUpdate: bible.hasPendingUpdate,
                            size: bible.version.size?.int64Value
                        ))
                        .font(.caption)
                        .foregroundStyle(statusColor(download))
                        if bible.isWaitingForDownload {
                            Text(strings.text("waiting_for_download"))
                                .font(.caption)
                                .foregroundStyle(Color.accentColor)
                        }
                        if let progress = download.progress {
                            ProgressView(value: progress)
                                .tint(download == .paused(progress: progress) ? Color.secondary : Color.accentColor)
                        }
                    }
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(bible.isSelected ? .isSelected : [])
            Spacer(minLength: 0)
            actions(download: download, id: id)
        }
    }

    private func statusColor(_ download: BibleDownloadKind) -> Color {
        download == .downloaded && bible.hasPendingUpdate ? .accentColor : .secondary
    }

    @ViewBuilder
    private func actions(download: BibleDownloadKind, id: String) -> some View {
        switch download {
        case .notStarted:
            actionButton(strings.text("download"), systemImage: "arrow.down.circle") {
                onEvent(BibleVersionUiEventOnDownload(id: id))
            }
        case .downloaded:
            if bible.hasPendingUpdate {
                actionButton(strings.text("update"), systemImage: "arrow.triangle.2.circlepath") {
                    onEvent(BibleVersionUiEventOnUpdate(id: id))
                }
            } else {
                deleteButton(id: id)
            }
        case .downloading:
            deleteButton(id: id)
            actionButton(strings.text("pause"), systemImage: "pause.circle") {
                onEvent(BibleVersionUiEventOnPause(id: id))
            }
        case .paused:
            deleteButton(id: id)
            actionButton(strings.text("resume"), systemImage: "play.circle") {
                onEvent(BibleVersionUiEventOnResume(id: id))
            }
        }
    }

    private func deleteButton(id: String) -> some View {
        actionButton(strings.text("delete"), systemImage: "trash", tint: .secondary) {
            onEvent(BibleVersionUiEventOnDelete(id: id))
        }
    }

    private func actionButton(
        _ title: String,
        systemImage: String,
        tint: Color = .accentColor,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .font(.title2)
                .foregroundStyle(tint)
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(title)
    }
}

/// The version's short name in a rounded square, filled when it's the default version.
struct BibleVersionAbbreviation: View {
    private static let maxLength = 3
    private static let size: CGFloat = 36
    private static let cornerRadius: CGFloat = 10

    let versionId: String
    let isSelected: Bool

    var body: some View {
        Text(versionId.prefix(Self.maxLength).uppercased())
            .font(.caption.weight(.semibold))
            .foregroundStyle(isSelected ? Color.white : Color.accentColor)
            .frame(width: Self.size, height: Self.size)
            .background(
                isSelected ? Color.accentColor : Color.accentColor.opacity(0.15),
                in: RoundedRectangle(cornerRadius: Self.cornerRadius)
            )
            .accessibilityHidden(true)
    }
}
