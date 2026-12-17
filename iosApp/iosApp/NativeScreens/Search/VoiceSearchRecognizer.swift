import AVFoundation
import Shared
import Speech
#if os(iOS)
import UIKit
#else
import AppKit
#endif

/// What a voice search reports, which each screen turns into its own ViewModel's voice search events.
enum VoiceSearchReport {
    /// What it understood so far, while the person still speaks.
    case transcript(String)
    /// What it understood once the person stopped, possibly empty.
    case result(String)
    case failure(BookVoiceSearchFailure)
    /// The Mac's inputs, once the microphone is allowed.
    case microphonesAvailable([BookMicrophone], defaultMicrophoneId: String?)
    /// The picked input couldn't be captured, so this session listens on the default one.
    case pickedMicrophoneUnavailable
}

/// Runs a voice search (the Books and the Episodes tabs): asks for speech recognition and the microphone, listens in
/// the app language, and reports what it hears through `onReport`. On the Mac it also reports the microphones and
/// listens on the one picked.
@MainActor
final class VoiceSearchRecognizer {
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
    #if os(macOS)
    private var microphoneCapture: VoiceSearchMicrophoneCapture?
    /// The inputs reported for this session, where the picked one is looked up instead of discovering them again.
    private var microphones: [AVCaptureDevice] = []
    #endif
    private var onReport: ((VoiceSearchReport) -> Void)?
    /// Goes up on every start and stop, so callbacks of a session that ended (permission prompts still open, a
    /// cancelled task's error) can tell they are stale and do nothing.
    private var session = 0
    /// What the recognizer heard last in this session, reported if it then ends in an error instead of a final result.
    private var lastTranscript = ""
    #if os(iOS)
    private var previousAudioSession: (category: AVAudioSession.Category, mode: AVAudioSession.Mode, options: AVAudioSession.CategoryOptions)?
    #endif

    private static var availableLanguages: Set<String> = []

    /// Whether this device recognizes speech in the app language: the microphone button only shows where it does.
    /// Cached per language once available, since the toolbar asks on every render; an unavailable answer (no network
    /// for a server-only language) is asked again, so the button comes back once recognition does.
    static func isAvailable(languageTag: String) -> Bool {
        if availableLanguages.contains(languageTag) { return true }
        guard let locale = speechLocale(forLanguageTag: languageTag) else { return false }
        let isAvailable = SFSpeechRecognizer(locale: locale)?.isAvailable == true
        if isAvailable { availableLanguages.insert(languageTag) }
        return isAvailable
    }

    /// The recognizer locale for an app language ("en", "pt-BR", "es"): that exact locale when the recognizer has
    /// it, otherwise a common region of the same language (en-US, pt-BR, es-ES), otherwise any region of it.
    static func speechLocale(forLanguageTag languageTag: String) -> Locale? {
        let supported = SFSpeechRecognizer.supportedLocales()
        func tag(_ locale: Locale) -> String { locale.identifier.replacingOccurrences(of: "_", with: "-") }
        if let exact = supported.first(where: { tag($0) == languageTag }) { return exact }
        let language = Locale(identifier: languageTag).language.languageCode?.identifier ?? languageTag
        let commonRegion = ["en": "en-US", "pt": "pt-BR", "es": "es-ES"][language]
        if let common = supported.first(where: { tag($0) == commonRegion }) { return common }
        return supported
            .filter { $0.language.languageCode?.identifier == language }
            .min { tag($0) < tag($1) }
    }

    func start(languageTag: String, microphoneId: String?, onReport: @escaping (VoiceSearchReport) -> Void) {
        stop()
        self.onReport = onReport
        lastTranscript = ""
        guard let locale = Self.speechLocale(forLanguageTag: languageTag) else {
            fail(.unavailable)
            return
        }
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
                            self.reportMicrophones()
                            self.listen(locale: locale, microphoneId: microphoneId)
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
        stopMicrophoneCapture()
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

    private func reportMicrophones() {
        #if os(macOS)
        microphones = VoiceSearchMicrophones.all()
        onReport?(.microphonesAvailable(
            microphones.map { BookMicrophone(id: $0.uniqueID, name: $0.localizedName) },
            defaultMicrophoneId: VoiceSearchMicrophones.defaultId
        ))
        #endif
    }

    /// Captures the picked microphone into `request`. False for the default one, or one that is gone, which the audio
    /// engine listens on.
    private func startMicrophoneCapture(
        microphoneId: String?,
        request: SFSpeechAudioBufferRecognitionRequest
    ) -> Bool {
        #if os(macOS)
        guard let microphoneId, microphoneId != VoiceSearchMicrophones.defaultId else { return false }
        if let device = microphones.first(where: { $0.uniqueID == microphoneId }) {
            let current = session
            microphoneCapture = VoiceSearchMicrophoneCapture(device: device, request: request) {
                Task { @MainActor [weak self] in
                    guard let self, self.session == current else { return }
                    self.listenOnDefaultInstead(request: request)
                }
            }
        }
        if microphoneCapture == nil {
            onReport?(.pickedMicrophoneUnavailable)
        }
        return microphoneCapture != nil
        #else
        return false
        #endif
    }

    #if os(macOS)
    /// Goes on with the default microphone when the picked one fails after it was started.
    private func listenOnDefaultInstead(request: SFSpeechAudioBufferRecognitionRequest) {
        // Why: the start and the runtime error can both report the same failure.
        guard microphoneCapture != nil else { return }
        stopMicrophoneCapture()
        onReport?(.pickedMicrophoneUnavailable)
        do {
            if try !startAudioEngine(request: request) {
                fail(.unavailable)
            }
        } catch {
            dlog("Voice search could not listen on the default microphone: \(error)", tag: "VOICE_SEARCH")
            fail(.notunderstood)
        }
    }
    #endif

    private func stopMicrophoneCapture() {
        #if os(macOS)
        microphoneCapture?.stop()
        microphoneCapture = nil
        #endif
    }

    /// Feeds the default microphone into `request`. False when there is none to listen on.
    private func startAudioEngine(request: SFSpeechAudioBufferRecognitionRequest) throws -> Bool {
        let inputNode = audioEngine.inputNode
        let format = inputNode.outputFormat(forBus: 0)
        // A Mac with no microphone, or an input another app holds (a call), has no format, and a tap on it
        // raises an exception Swift can't catch.
        guard format.sampleRate > 0, format.channelCount > 0 else { return false }
        inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
            request.append(buffer)
        }
        hasTap = true
        audioEngine.prepare()
        try audioEngine.start()
        return true
    }

    private func listen(locale: Locale, microphoneId: String?) {
        guard let recognizer = SFSpeechRecognizer(locale: locale), recognizer.isAvailable else {
            fail(.unavailable)
            return
        }
        do {
            // The input's format follows the audio session's category, so it is read once the session records.
            try prepareAudioSession()
            let request = SFSpeechAudioBufferRecognitionRequest()
            request.shouldReportPartialResults = true
            if !startMicrophoneCapture(microphoneId: microphoneId, request: request) {
                guard try startAudioEngine(request: request) else {
                    fail(.unavailable)
                    return
                }
            }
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
            dlog("Voice search could not start listening: \(error)", tag: "VOICE_SEARCH")
            fail(.notunderstood)
        }
    }

    private func handle(transcript: String?, isFinal: Bool, hasFailed: Bool) {
        if isFinal || hasFailed {
            finish(.result(transcript ?? lastTranscript))
            return
        }
        if let transcript {
            lastTranscript = transcript
            onReport?(.transcript(transcript))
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
                self.stopMicrophoneCapture()
                self.request?.endAudio()
                if self.audioEngine.isRunning {
                    self.audioEngine.stop()
                }
            }
        }
    }

    private func fail(_ failure: BookVoiceSearchFailure) {
        finish(.failure(failure))
    }

    /// Ends the session with its last report.
    private func finish(_ report: VoiceSearchReport) {
        let onReport = onReport
        self.onReport = nil
        stop()
        onReport?(report)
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
        // Why: hands the session back so audio voice search ducked resumes; while a chapter of ours is still playing
        // the system refuses (the session is busy), which keeps that chapter going.
        try? session.setActive(false, options: .notifyOthersOnDeactivation)
        #endif
    }
}
