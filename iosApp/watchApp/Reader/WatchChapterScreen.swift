import SwiftUI
import WatchShared

/// The passage an episode talks about. It isn't a day of the plan, so there is nothing to mark, and a swipe goes back
/// to the episode.
struct WatchChapterScreen: View {
    let route: WatchChapterRoute

    var body: some View {
        WatchPresenterView(
            createHolder: {
                try WatchScreens.shared.createChapter(bookId: route.bookId, chapterNumber: Int32(route.chapterNumber))
            },
            onAction: { _ in }
        ) { uiState, presenter in
            if let state = uiState as? WatchChapterUiStateLoaded {
                WatchChapterTextView(
                    content: state.content,
                    title: title,
                    details: state.versionId,
                    version: nil,
                    onRetryClick: { presenter.onEvent(event: WatchChapterUiEventOnRetryClick.shared) }
                ) {
                    EmptyView()
                }
            } else {
                ProgressView()
                    .navigationTitle {
                        Text(title)
                            .foregroundStyle(.tint)
                    }
            }
        }
    }

    private var title: String {
        WatchText.text("chapter_title", WatchScreens.shared.getBookName(bookId: route.bookId), route.chapterNumber)
    }
}
