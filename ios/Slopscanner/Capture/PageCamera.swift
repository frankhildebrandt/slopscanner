import AVFoundation
import CoreMotion
import ScannerCore
import UIKit

/// The camera on the back. It never reports faster than its `views` are taken. Everything that changes stays on its `queue`.
final class PageCamera: NSObject, @unchecked Sendable {
    static var isAvailable: Bool { device != nil }

    let session = AVCaptureSession()
    let views: AsyncStream<CameraView>
    private let onView: AsyncStream<CameraView>.Continuation
    private let queue = DispatchQueue(label: "camera")
    private let photoOutput = AVCapturePhotoOutput()
    private let videoOutput = AVCaptureVideoDataOutput()
    private let motion = CMMotionManager()
    private var lastReport: TimeInterval = 0

    /// The width of the screen divided by its height.
    private var aspect: CGFloat = 3 / 4
    private var onPhoto: CheckedContinuation<URL, any Error>?

    private static var device: AVCaptureDevice? { .default(.builtInWideAngleCamera, for: .video, position: .back) }

    override init() {
        (views, onView) = AsyncStream.makeStream(bufferingPolicy: .bufferingNewest(1))
        super.init()
    }

    func start() {
        queue.async { [self] in
            if session.inputs.isEmpty { connect() }
            session.startRunning()
            motion.startAccelerometerUpdates()
        }
    }

    func stop() {
        queue.async { [self] in
            session.stopRunning()
            motion.stopAccelerometerUpdates()
        }
    }

    /// Pictures and photos show what fits into the `screen` and nothing else.
    func fill(_ screen: CGSize) {
        guard screen.height > 0 else { return }
        queue.async { [self] in aspect = screen.width / screen.height }
    }

    /// iOS turns the lamp off when the app is left, so this is meant to be called again and again.
    func turnLamp(_ isOn: Bool) {
        queue.async {
            guard let device = Self.device, device.hasTorch, isOn != (device.torchMode == .on), (try? device.lockForConfiguration()) != nil else { return }
            device.torchMode = isOn ? .on : .off
            device.unlockForConfiguration()
        }
    }

    /// Takes a photo in full size. iOS plays the usual sound on its own.
    func takePhoto() async throws -> URL {
        try await withCheckedThrowingContinuation { continuation in
            queue.async { [self] in
                guard photoOutput.connection(with: .video)?.isActive == true, onPhoto == nil else {
                    continuation.resume(throwing: CocoaError(.featureUnsupported))
                    return
                }
                onPhoto = continuation
                let settings = AVCapturePhotoSettings(format: [
                    AVVideoCodecKey: AVVideoCodecType.jpeg, AVVideoCompressionPropertiesKey: [AVVideoQualityKey: 1.0],
                ])
                settings.photoQualityPrioritization = .quality
                turnPhoto()
                photoOutput.capturePhoto(with: settings, delegate: self)
            }
        }
    }

    /// The app is always upright, so only the way down tells how the device is held in front of a wall.
    private func turnPhoto() {
        guard let connection = photoOutput.connection(with: .video) else { return }
        let down = motion.accelerometerData?.acceleration ?? CMAcceleration()
        let quarters = ScannerCore.capture.quartersToUpright(right: -down.x, top: -down.y, out: -down.z)
        let angle = (CGFloat.portrait + 90 * CGFloat(quarters)).truncatingRemainder(dividingBy: 360)
        if connection.isVideoRotationAngleSupported(angle) { connection.videoRotationAngle = angle }
    }

    private func connect() {
        guard let device = Self.device, let input = try? AVCaptureDeviceInput(device: device) else { return }
        session.beginConfiguration()
        session.sessionPreset = .photo
        session.addInput(input)
        session.addOutput(photoOutput)
        session.addOutput(videoOutput)
        photoOutput.maxPhotoQualityPrioritization = .quality
        videoOutput.videoSettings = [kCVPixelBufferPixelFormatTypeKey as String: kCVPixelFormatType_32BGRA]
        videoOutput.setSampleBufferDelegate(self, queue: queue)
        for output in [photoOutput, videoOutput] { output.connection(with: .video)?.videoRotationAngle = .portrait }
        session.commitConfiguration()
    }
}

extension PageCamera: AVCaptureVideoDataOutputSampleBufferDelegate {
    func captureOutput(_ output: AVCaptureOutput, didOutput buffer: CMSampleBuffer, from connection: AVCaptureConnection) {
        let now = ProcessInfo.processInfo.systemUptime
        guard now - lastReport >= CameraView.interval, let device = Self.device,
              let image = autoreleasepool(invoking: { buffer.imageBuffer?.smallImage(aspect: aspect) }) else { return }
        lastReport = now
        onView.yield(CameraView(
            image: image, time: now, light: device.lightValue,
            isFocused: !device.isAdjustingFocus, isAtNearLimit: device.isAtNearLimit
        ))
    }
}

extension PageCamera: AVCapturePhotoCaptureDelegate {
    func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: (any Error)?) {
        queue.async { [self] in
            finish(with: Result {
                if let error { throw error }
                return try photo.save(aspect: aspect)
            })
        }
    }

    /// Comes last in any case, even if there is no photo because a call or another app has interrupted the camera.
    func photoOutput(_ output: AVCapturePhotoOutput, didFinishCaptureFor settings: AVCaptureResolvedPhotoSettings, error: (any Error)?) {
        queue.async { [self] in finish(with: .failure(error ?? CocoaError(.fileWriteUnknown))) }
    }

    /// Only the first result counts.
    private func finish(with result: Result<URL, any Error>) {
        onPhoto?.resume(with: result)
        onPhoto = nil
    }
}

private extension AVCaptureDevice {
    var lightValue: Double {
        ScannerCore.capture.lightValue(aperture: Double(lensAperture), seconds: exposureDuration.seconds, iso: Double(iso))
    }

    /// The position goes from 0 for the shortest distance to 1.
    var isAtNearLimit: Bool { isFocusModeSupported(.continuousAutoFocus) && lensPosition < 0.02 }
}

private extension AVCapturePhoto {
    /// Loses nothing. How much space a photo may take is only decided when the scan is saved. The `aspect` is the one of the
    /// upright screen, but the photo may have been taken sideways.
    func save(aspect: CGFloat) throws -> URL {
        guard let image = fileDataRepresentation().flatMap(UIImage.init),
              let data = image.cut(to: image.size.width > image.size.height ? 1 / aspect : aspect).pngData() else {
            throw CocoaError(.fileWriteUnknown)
        }
        let file = URL.newPhoto(type: "png")
        try data.write(to: file)
        return file
    }
}

extension CGFloat {
    /// Sensors are mounted sideways, and the app is always upright.
    static let portrait: CGFloat = 90
}
