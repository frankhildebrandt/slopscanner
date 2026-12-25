import AVFoundation
import SwiftUI

/// Shows the camera once the user has allowed it. iOS restarts the app if they do so in the settings.
struct CameraAccess: View {
    /// Gets the files of all photos, or none if the user has changed their mind.
    let onEnd: ([URL]) -> Void
    @State private var isAllowed: Bool?

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            switch isAllowed {
            case true?: CaptureScreen(onEnd: onEnd)
            case false?: CameraDenied { onEnd([]) }
            case nil: EmptyView()
            }
        }
        .environment(\.colorScheme, .dark)
        .task { isAllowed = await AVCaptureDevice.requestAccess(for: .video) }
    }
}

private struct CameraDenied: View {
    let onClose: () -> Void
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(spacing: 16) {
            Text(.cameraDenied).multilineTextAlignment(.center)
            Button(.openSettings) { openURL(URL(string: UIApplication.openSettingsURLString)!) }.glassButton(isProminent: true)
            Button(.cancel, action: onClose)
        }
        .padding(40)
    }
}
