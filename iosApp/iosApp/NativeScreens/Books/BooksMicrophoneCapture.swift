#if os(macOS)
import AVFoundation
import Speech

/// The Mac's audio inputs. Voice search on iPhone and iPad leaves the choice to the system, which routes it.
enum BooksMicrophones {
    static func all() -> [AVCaptureDevice] {
        AVCaptureDevice.DiscoverySession(deviceTypes: [.microphone], mediaType: .audio, position: .unspecified)
            .devices
            // Why: the aggregate an audio engine builds over the default input is not an input of the Mac.
            .filter { !$0.uniqueID.hasPrefix("CADefaultDeviceAggregate") }
    }

    static var defaultId: String? {
        AVCaptureDevice.default(for: .audio)?.uniqueID
    }
}

/// Feeds one microphone to a recognition request. Used for an input other than the system's default, which the audio
/// engine can't be pointed at without its format going stale.
final class BooksMicrophoneCapture: NSObject, AVCaptureAudioDataOutputSampleBufferDelegate, @unchecked Sendable {
    private let captureSession = AVCaptureSession()
    private let output = AVCaptureAudioDataOutput()
    // Why: starting and stopping wait for the sample callbacks, which would deadlock on the queue that delivers them.
    private let sessionQueue = DispatchQueue(label: "com.quare.bibleplanner.voice-search-microphone")
    private let sampleQueue = DispatchQueue(label: "com.quare.bibleplanner.voice-search-microphone-samples")
    private let request: SFSpeechAudioBufferRecognitionRequest

    /// Nil when the input can't be captured, so the caller listens on the default one.
    init?(device: AVCaptureDevice, request: SFSpeechAudioBufferRecognitionRequest) {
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
        sessionQueue.async { [captureSession] in captureSession.startRunning() }
    }

    func stop() {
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
