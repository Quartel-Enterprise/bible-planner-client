import Shared
import SwiftUI

/// Why the chapter can't show: its version isn't downloaded yet (with the download's progress), or an unknown error.
struct ReadErrorView: View {
    let header: ReadHeaderUiModel
    let error: any ReadContentUiStateError
    let strings: ReadText
    let onEvent: (any ReadUiEvent) -> Void

    var body: some View {
        if let notFound = error as? ReadContentUiStateErrorChapterNotFound, let problem = notFound.problem {
            problemView(problem, notFound: notFound)
        } else {
            plainError
        }
    }

    /// What keeps the version from downloading: offering the download again would only fail again.
    @ViewBuilder
    private func problemView(
        _ problem: any BibleDownloadProblemModel,
        notFound: ReadContentUiStateErrorChapterNotFound
    ) -> some View {
        let onDownload = { onEvent(ReadUiEventOnDownloadSelectedVersionClick.shared) }
        let onReadDownloaded: (() -> Void)? = notFound.readableVersionId == nil
            ? nil
            : { onEvent(ReadUiEventOnReadInDownloadedVersionClick.shared) }
        if let connection = problem as? BibleDownloadProblemModelConnection {
            ConnectionFailureView(
                cause: connection.cause,
                subject: \.chapter,
                onRetry: onDownload,
                // Only a download the person already asked for goes on by itself.
                retriesByItself: notFound.downloadStatus is any DownloadStatusModelInProgress,
                onReadDownloaded: onReadDownloaded
            )
            .id(connection.cause)
        } else {
            StorageFailureView(
                onManageVersions: { onEvent(ReadUiEventManageBibleVersions.shared) },
                onRetry: onDownload,
                onReadDownloaded: onReadDownloaded
            )
        }
    }

    private var plainError: some View {
        // Centered while it fits, and scrollable once Dynamic Type makes it taller than the screen.
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 16) {
                    if let notFound = error as? ReadContentUiStateErrorChapterNotFound {
                        chapterNotFound(notFound)
                    } else {
                        unknownError
                    }
                }
                .multilineTextAlignment(.center)
                .padding(24)
                .frame(maxWidth: 480)
                .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
    }

    @ViewBuilder
    private var unknownError: some View {
        Image(systemName: "exclamationmark.triangle")
            .font(.largeTitle)
            .foregroundStyle(.secondary)
            .accessibilityHidden(true)
        Text(strings.text("unknown_error"))
        Button {
            onEvent(error.errorUiEvent)
        } label: {
            Label(strings.text("retry"), systemImage: "arrow.clockwise")
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .controlSize(.large)
    }

    @ViewBuilder
    private func chapterNotFound(_ notFound: ReadContentUiStateErrorChapterNotFound) -> some View {
        Image(systemName: "arrow.down.circle")
            .font(.largeTitle)
            .foregroundStyle(.secondary)
            .accessibilityHidden(true)
        Text(
            strings.format(
                "chapter_not_downloaded",
                strings.bookName(header.bookId),
                Int(header.chapterNumber),
                notFound.selectedBibleVersionName
            )
        )
        let sizeInBytes = notFound.versionSizeInBytes?.int64Value
        if let downloading = notFound.downloadStatus as? DownloadStatusModelInProgressDownloading {
            progress(
                downloading.progress,
                status: strings.format("downloading_progress", strings.percent(downloading.progress)),
                sizeInBytes: sizeInBytes
            )
        } else if let paused = notFound.downloadStatus as? DownloadStatusModelInProgressPaused {
            progress(
                paused.progress,
                status: strings.format("paused_progress", strings.percent(paused.progress)),
                sizeInBytes: sizeInBytes
            )
            downloadButton(strings.text("resume_download"), systemImage: "play.fill")
        } else {
            downloadButton(
                sizeInBytes.map { strings.format("download_version_with_size", strings.fileSize($0)) }
                    ?? strings.text("download_version"),
                systemImage: "arrow.down.circle"
            )
        }
        Button(strings.text("manage_bible_versions")) {
            onEvent(ReadUiEventManageBibleVersions.shared)
        }
    }

    private func progress(_ progress: Float, status: String, sizeInBytes: Int64?) -> some View {
        VStack(spacing: 8) {
            ProgressView(value: Double(progress))
                .frame(maxWidth: 240)
            Text(statusText(status, progress: progress, sizeInBytes: sizeInBytes))
                .font(.footnote)
                .foregroundStyle(.secondary)
                .monospacedDigit()
        }
        .accessibilityElement(children: .combine)
    }

    private func statusText(_ status: String, progress: Float, sizeInBytes: Int64?) -> String {
        guard let sizeInBytes else { return status }
        let downloadedBytes = Int64(Double(sizeInBytes) * Double(progress))
        let sizeProgress = strings.format(
            "size_progress",
            strings.fileSize(downloadedBytes),
            strings.fileSize(sizeInBytes)
        )
        return strings.format("status_with_size", status, sizeProgress)
    }

    private func downloadButton(_ title: String, systemImage: String) -> some View {
        Button {
            onEvent(ReadUiEventOnDownloadSelectedVersionClick.shared)
        } label: {
            Label(title, systemImage: systemImage)
        }
        .buttonStyle(.borderedProminent)
        .buttonBorderShape(.capsule)
        .controlSize(.large)
    }
}
