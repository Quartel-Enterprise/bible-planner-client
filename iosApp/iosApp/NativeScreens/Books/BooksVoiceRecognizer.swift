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
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private var endTimer: Timer?
    private var hasReported = false
    private var hasTap = false
    private var onEvent: ((BooksUiEvent) -> Void)?
    #if os(iOS)
    private var previousAudioSession: (category: AVAudioSession.Category, mode: AVAudioSession.Mode, options: AVAudioSession.CategoryOptions)?
    #endif

    /// Whether this device recognizes speech in the app language: the microphone button only shows where it does.
    static func isAvailable(locale: Locale) -> Bool {
        SFSpeechRecognizer(locale: locale)?.isAvailable == true
    }

    func start(locale: Locale, onEvent: @escaping (BooksUiEvent) -> Void) {
        stop()
        self.onEvent = onEvent
        hasReported = false
        SFSpeechRecognizer.requestAuthorization { status in
            Task { @MainActor in
                guard status == .authorized else {
                    self.fail(.microphonedenied)
                    return
                }
                Self.requestMicrophone { isGranted in
                    Task { @MainActor in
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
        endTimer?.invalidate()
        endTimer = nil
        task?.cancel()
        task = nil
        request = nil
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

    static func openMicrophoneSettings() {
        #if os(iOS)
        if let url = URL(string: UIApplication.openSettingsURLString) {
            UIApplication.shared.open(url)
        }
        #else
        if let url = URL(string: "x-apple.systempreferences:com.apple.preference.security?Privacy_Microphone") {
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
            try prepareAudioSession()
            let request = SFSpeechAudioBufferRecognitionRequest()
            request.shouldReportPartialResults = true
            let inputNode = audioEngine.inputNode
            let format = inputNode.outputFormat(forBus: 0)
            // A Mac with no microphone, or an input another app holds (a call), has no format, and a tap on it
            // raises an exception Swift can't catch.
            guard format.sampleRate > 0, format.channelCount > 0 else {
                fail(.unavailable)
                return
            }
            inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
                request.append(buffer)
            }
            hasTap = true
            audioEngine.prepare()
            try audioEngine.start()
            self.request = request
            task = recognizer.recognitionTask(with: request) { [weak self] result, error in
                let transcript = result?.bestTranscription.formattedString
                let isFinal = result?.isFinal == true
                let hasFailed = error != nil
                Task { @MainActor in
                    self?.handle(transcript: transcript, isFinal: isFinal, hasFailed: hasFailed)
                }
            }
            scheduleEnd(after: silenceThatEnds)
        } catch {
            dlog("Voice search could not start listening: \(error)", tag: "BOOKS")
            fail(.notunderstood)
        }
    }

    private func handle(transcript: String?, isFinal: Bool, hasFailed: Bool) {
        guard !hasReported else { return }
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
        endTimer = Timer.scheduledTimer(withTimeInterval: interval, repeats: false) { [weak self] _ in
            Task { @MainActor in
                self?.request?.endAudio()
                if self?.audioEngine.isRunning == true {
                    self?.audioEngine.stop()
                }
            }
        }
    }

    private func fail(_ failure: BookVoiceSearchFailure) {
        report(BooksUiEventOnVoiceSearchFailure(failure: failure))
    }

    private func report(_ event: BooksUiEvent) {
        hasReported = true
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
        #endif
    }
}
