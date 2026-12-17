#if os(macOS)
import AVFoundation
import CoreAudio
import Speech

/// The Mac's audio inputs. Voice search on iPhone and iPad leaves the choice to the system, which routes it.
enum VoiceSearchMicrophones {
    static func all() -> [AVCaptureDevice] {
        AVCaptureDevice.DiscoverySession(deviceTypes: [.microphone], mediaType: .audio, position: .unspecified)
            .devices
            // Why: the aggregate an audio engine builds over the default input is not an input of the Mac.
            .filter { !isEngineAggregate($0.uniqueID) }
    }

    static var defaultId: String? {
        let id = AVCaptureDevice.default(for: .audio)?.uniqueID
        // Why: once an audio engine ran, the default can be its aggregate, so the system is asked for the real one.
        guard let id, isEngineAggregate(id) else { return id }
        return systemDefaultInputId()
    }

    private static func isEngineAggregate(_ id: String) -> Bool {
        id.hasPrefix("CADefaultDeviceAggregate")
    }

    private static func systemDefaultInputId() -> String? {
        var address = AudioObjectPropertyAddress(
            mSelector: kAudioHardwarePropertyDefaultInputDevice,
            mScope: kAudioObjectPropertyScopeGlobal,
            mElement: kAudioObjectPropertyElementMain
        )
        var device = AudioDeviceID(0)
        var size = UInt32(MemoryLayout<AudioDeviceID>.size)
        let system = AudioObjectID(kAudioObjectSystemObject)
        guard AudioObjectGetPropertyData(system, &address, 0, nil, &size, &device) == noErr else { return nil }
        address.mSelector = kAudioDevicePropertyDeviceUID
        var uid: Unmanaged<CFString>?
        size = UInt32(MemoryLayout<Unmanaged<CFString>?>.size)
        guard AudioObjectGetPropertyData(device, &address, 0, nil, &size, &uid) == noErr else { return nil }
        return uid?.takeRetainedValue() as String?
    }
}

/// Feeds one microphone to a recognition request. Used for an input other than the system's default, which the audio
/// engine can't be pointed at without its format going stale.
final class VoiceSearchMicrophoneCapture: NSObject, AVCaptureAudioDataOutputSampleBufferDelegate, @unchecked Sendable {
    private let captureSession = AVCaptureSession()
    private let output = AVCaptureAudioDataOutput()
    // Why: starting and stopping wait for the sample callbacks, which would deadlock on the queue that delivers them.
    private let sessionQueue = DispatchQueue(label: "com.quare.bibleplanner.voice-search-microphone")
    private let sampleQueue = DispatchQueue(label: "com.quare.bibleplanner.voice-search-microphone-samples")
    private let request: SFSpeechAudioBufferRecognitionRequest

    private var errorObserver: NSObjectProtocol?

    /// Nil when the input can't be captured, so the caller listens on the default one. `onFailure` says the same of
    /// one that only turns out unusable once it starts, such as an input another app holds.
    init?(
        device: AVCaptureDevice,
        request: SFSpeechAudioBufferRecognitionRequest,
        onFailure: @escaping @Sendable () -> Void
    ) {
        self.request = request
        super.init()
        guard let input = try? AVCaptureDeviceInput(device: device),
              captureSession.canAddInput(input),
              captureSession.canAddOutput(output)
        else { return nil }
        captureSession.addInput(input)
        captureSession.addOutput(output)
        output.setSampleBufferDelegate(self, queue: sampleQueue)
        // Why: starting a capture session blocks until the device answers, which can take a while over Bluetooth.
        errorObserver = NotificationCenter.default.addObserver(
            forName: AVCaptureSession.runtimeErrorNotification,
            object: captureSession,
            queue: nil
        ) { _ in onFailure() }
        sessionQueue.async { [captureSession] in
            captureSession.startRunning()
            if !captureSession.isRunning { onFailure() }
        }
    }

    func stop() {
        if let errorObserver {
            NotificationCenter.default.removeObserver(errorObserver)
            self.errorObserver = nil
        }
        output.setSampleBufferDelegate(nil, queue: nil)
        sessionQueue.async { [captureSession] in captureSession.stopRunning() }
    }

    func captureOutput(
        _ output: AVCaptureOutput,
        didOutput sampleBuffer: CMSampleBuffer,
        from connection: AVCaptureConnection
    ) {
        request.appendAudioSampleBuffer(sampleBuffer)
    }
}
#endif
