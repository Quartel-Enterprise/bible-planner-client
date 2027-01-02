import Shared
import SwiftUI

/// What a screen shows when the connection kept it from loading: `subject` says what is missing ("The study didn't
/// load.") and the cause explains it. It tries again by itself once what failed works.
struct ConnectionFailureView: View {
    let cause: ConnectionFailureCause
    let subject: KeyPath<ConnectionSubjects, String>
    let onRetry: () -> Void
    /// False where trying again alone would start a download nobody asked for.
    var retriesByItself = true
    /// What trying again alone does, where it isn't what the button does.
    var onFixed: (() -> Void)?
    /// Shows the text in a version already here, in place of the page about the connection.
    var onReadDownloaded: (() -> Void)?
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ConnectionText(localization: localization)
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 12) {
                    ConnectionAnimationView(illustration: cause.toIllustration())
                        // A phone on its side keeps the buttons in sight.
                        .frame(maxWidth: proxy.size.height < 420 ? 120 : 260)
                    Text(strings.title(cause))
                        .font(.title2.bold())
                        .accessibilityAddTraits(.isHeader)
                    Text("\(strings.text(ConnectionSubjects()[keyPath: subject])) \(strings.message(cause, isAboutChapter: subject == \.chapter))")
                        .foregroundStyle(.secondary)
                    if let onReadDownloaded, cause == .offline, cause.fix == nil {
                        // Nothing here can connect the device, so what helps is the text that is already on it.
                        ConnectionFilledButton(title: strings.text("read_downloaded"), action: onReadDownloaded)
                            .padding(.top, 4)
                        Button(strings.text("retry"), action: onRetry)
                    } else {
                        ConnectionActionButton(cause: cause, strings: strings, isRetrying: false, onRetry: onRetry, onFix: nil)
                            .padding(.top, 4)
                        if let onReadDownloaded {
                            Button(strings.text("read_downloaded"), action: onReadDownloaded)
                        } else {
                            Button(strings.text("understand")) {
                                NativeConnection.shared.openTrouble(cause: cause)
                            }
                        }
                    }
                    // An AI request that failed alone is not repeated, so the study promises it only for a lost network.
                    if retriesByItself, subject != \.study || cause.fix != nil || cause == .offline {
                        ConnectionAutoRetryLabel(
                            cause: cause,
                            strings: strings,
                            showsButton: cause.fix != nil,
                            onRetry: onRetry
                        )
                    } else if cause.fix != nil {
                        // The filled button opens the fix, so this is the only way to try again.
                        Button(strings.text("retry_now"), action: onRetry)
                            .font(.footnote)
                            .buttonStyle(.borderless)
                    }
                }
                .multilineTextAlignment(.center)
                .padding(24)
                .frame(maxWidth: 480)
                .frame(maxWidth: .infinity, minHeight: proxy.size.height)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .followingAppLanguage($localization)
        .countingAsConnectionFailure()
        .retryingWhenFixed(retriesByItself ? cause : nil, isCostly: subject == \.study, onRetry: onFixed ?? onRetry)
    }
}

/// The string keys of what each screen could not show.
struct ConnectionSubjects {
    let study = "subject_study"
    let episodes = "subject_episodes"
    let versions = "subject_versions"
    let chapter = "subject_chapter"
}

/// The one filled button: it opens what fixes the connection, or tries again where there is nothing to open.
struct ConnectionActionButton: View {
    let cause: ConnectionFailureCause
    let strings: ConnectionText
    let isRetrying: Bool
    let onRetry: () -> Void
    /// Runs in place of opening the fix's address, for a screen whose ViewModel tracks it first.
    let onFix: (() -> Void)?

    var body: some View {
        ConnectionFilledButton(title: strings.text(cause.fix?.labelKey ?? (isRetrying ? "retrying" : "retry"))) {
            guard let fix = cause.fix else { return onRetry() }
            if let onFix {
                onFix()
            } else if let url = fix.url {
                PlatformActions.open(url)
            }
        }
        .disabled(isRetrying && cause.fix == nil)
    }
}

struct ConnectionFilledButton: View {
    let title: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .frame(maxWidth: 320)
        }
        .buttonStyle(.borderedProminent)
        .controlSize(.large)
    }
}

/// Says the app tries again by itself, with a small way to do it now.
struct ConnectionAutoRetryLabel: View {
    let cause: ConnectionFailureCause
    let strings: ConnectionText
    let showsButton: Bool
    var isRetrying = false
    let onRetry: () -> Void

    var body: some View {
        VStack(spacing: 2) {
            Text(strings.text(cause == .offline || cause == .captivePortal ? "auto_retry" : "auto_retry_alone"))
                .foregroundStyle(.secondary)
            if showsButton {
                Button(strings.text(isRetrying ? "retrying" : "retry_now"), action: onRetry)
                    .buttonStyle(.borderless)
                    .disabled(isRetrying)
            }
        }
        .font(.footnote)
    }
}
