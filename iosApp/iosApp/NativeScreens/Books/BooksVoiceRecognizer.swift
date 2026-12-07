import AVFoundation
import Shared
import Speech
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// Runs the Books voice search: asks for speech recognition and the microphone, listens in the app language, and
/// reports what it hears to the books' ViewModel through `onEvent`.
@MainActor
final class BooksVoiceRecognizer {
    /// How long a pause in speech ends the session, and how long it waits for the first word.
    private let pauseThatEnds: TimeInterval = 1.5
    private let silenceThatEnds: TimeInterval = 8

    private let audioEngine = AVAudioEngine()
    /// Kept for the session: a task whose recognizer is released stops delivering results.
    private var recognizer: SFSpeechRecognizer?
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private var endTimer: Timer?
    private var hasTap = false
    private var onEvent: ((BooksUiEvent) -> Void)?
    /// Goes up on every start and stop, so callbacks of a session that ended (permission prompts still open, a
    /// cancelled task's error) can tell they are stale and do nothing.
    private var session = 0
    #if os(iOS)
    private var previousAudioSession: (category: AVAudioSession.Category, mode: AVAudioSession.Mode, options: AVAudioSession.CategoryOptions)?
    #endif

    private static var availableLanguages: Set<String> = []

    /// Whether this device recognizes speech in the app language: the microphone button only shows where it does.
    /// Cached per language once available, since the toolbar asks on every render; an unavailable answer (no network
    /// for a server-only language) is asked again, so the button comes back once recognition does.
    static func isAvailable(locale: Locale) -> Bool {
        let key = locale.identifier
        if availableLanguages.contains(key) { return true }
        let isAvailable = SFSpeechRecognizer(locale: locale)?.isAvailable == true
        if isAvailable { availableLanguages.insert(key) }
        return isAvailable
    }

    func start(locale: Locale, onEvent: @escaping (BooksUiEvent) -> Void) {
        stop()
        self.onEvent = onEvent
        let current = session
        SFSpeechRecognizer.requestAuthorization { status in
            Task { @MainActor [weak self] in
                guard let self, self.session == current else { return }
                guard status == .authorized else {
                    self.fail(.microphonedenied)
                    return
                }
                Self.requestMicrophone { isGranted in
                    Task { @MainActor [weak self] in
                        guard let self, self.session == current else { return }
                        if isGranted {
                            self.listen(locale: locale)
                        } else {
                            self.fail(.microphonedenied)
                        }
                    }
                }
            }
        }
    }

    func stop() {
        session += 1
        endTimer?.invalidate()
        endTimer = nil
        task?.cancel()
        task = nil
        request = nil
        recognizer = nil
        if audioEngine.isRunning {
            audioEngine.stop()
        }
        // Why: touching inputNode creates the input before the microphone is allowed, so only a tap we put is removed.
        if hasTap {
            audioEngine.inputNode.removeTap(onBus: 0)
            hasTap = false
        }
        restoreAudioSession()
    }

    /// Opens the privacy pane of whichever permission is missing: speech recognition is asked for first.
    static func openMicrophoneSettings() {
        #if os(iOS)
        if let url = URL(string: UIApplication.openSettingsURLString) {
            UIApplication.shared.open(url)
        }
        #else
        let pane = SFSpeechRecognizer.authorizationStatus() == .authorized ? "Privacy_Microphone" : "Privacy_SpeechRecognition"
        if let url = URL(string: "x-apple.systempreferences:com.apple.preference.security?\(pane)") {
            NSWorkspace.shared.open(url)
        }
        #endif
    }

    private static func requestMicrophone(_ completion: @escaping @Sendable (Bool) -> Void) {
        #if os(iOS)
        AVAudioApplication.requestRecordPermission(completionHandler: completion)
        #else
        AVCaptureDevice.requestAccess(for: .audio, completionHandler: completion)
        #endif
    }

    private func listen(locale: Locale) {
        guard let recognizer = SFSpeechRecognizer(locale: locale), recognizer.isAvailable else {
            fail(.unavailable)
            return
        }
        do {
            // The input's format follows the audio session's category, so it is read once the session records.
            try prepareAudioSession()
            let inputNode = audioEngine.inputNode
            let format = inputNode.outputFormat(forBus: 0)
            // A Mac with no microphone, or an input another app holds (a call), has no format, and a tap on it
            // raises an exception Swift can't catch.
            guard format.sampleRate > 0, format.channelCount > 0 else {
                fail(.unavailable)
                return
            }
            let request = SFSpeechAudioBufferRecognitionRequest()
            request.shouldReportPartialResults = true
            inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
                request.append(buffer)
            }
            hasTap = true
            audioEngine.prepare()
            try audioEngine.start()
            self.request = request
            self.recognizer = recognizer
            let current = session
            task = recognizer.recognitionTask(with: request) { result, error in
                let transcript = result?.bestTranscription.formattedString
                let isFinal = result?.isFinal == true
                let hasFailed = error != nil
                Task { @MainActor [weak self] in
                    guard let self, self.session == current else { return }
                    self.handle(transcript: transcript, isFinal: isFinal, hasFailed: hasFailed)
                }
            }
            scheduleEnd(after: silenceThatEnds)
        } catch {
            dlog("Voice search could not start listening: \(error)", tag: "BOOKS")
            fail(.notunderstood)
        }
    }

    private func handle(transcript: String?, isFinal: Bool, hasFailed: Bool) {
        if isFinal || hasFailed {
            report(BooksUiEventOnVoiceSearchResult(transcript: transcript ?? ""))
            return
        }
        if let transcript {
            onEvent?(BooksUiEventOnVoiceSearchTranscript(transcript: transcript))
            scheduleEnd(after: pauseThatEnds)
        }
    }

    /// Ends the audio after a pause, which makes the recognizer send its final result.
    private func scheduleEnd(after interval: TimeInterval) {
        endTimer?.invalidate()
        let current = session
        endTimer = Timer.scheduledTimer(withTimeInterval: interval, repeats: false) { _ in
            Task { @MainActor [weak self] in
                guard let self, self.session == current else { return }
                self.request?.endAudio()
                if self.audioEngine.isRunning {
                    self.audioEngine.stop()
                }
            }
        }
    }

    private func fail(_ failure: BookVoiceSearchFailure) {
        report(BooksUiEventOnVoiceSearchFailure(failure: failure))
    }

    private func report(_ event: BooksUiEvent) {
        let onEvent = onEvent
        self.onEvent = nil
        stop()
        onEvent?(event)
    }

    private func prepareAudioSession() throws {
        #if os(iOS)
        let session = AVAudioSession.sharedInstance()
        previousAudioSession = (session.category, session.mode, session.categoryOptions)
        // Why: a chapter playing is ducked while the person speaks and comes back after, instead of stopping.
        try session.setCategory(.playAndRecord, mode: .measurement, options: [.duckOthers, .defaultToSpeaker])
        try session.setActive(true)
        #endif
    }

    private func restoreAudioSession() {
        #if os(iOS)
        guard let previous = previousAudioSession else { return }
        previousAudioSession = nil
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(previous.category, mode: previous.mode, options: previous.options)
        // Why: unless a chapter of ours is playing, the session is handed back so other apps' audio resumes.
        if previous.category != .playback {
            try? session.setActive(false, options: .notifyOthersOnDeactivation)
        }
        #endif
    }
}
