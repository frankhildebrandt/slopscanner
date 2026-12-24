import SwiftUI

/// Explains the one-time model download, shows its progress and offers to read once it is done.
struct ModelSheet: View {
    let installer: ModelInstaller
    let onRead: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(.readAccurately).font(.title2)
            switch installer.state {
            case .missing: step(.modelMissing, action: .modelDownload, perform: installer.start)
            case .failed: step(.modelFailed, action: .retry, perform: installer.start)
            case .ready: step(.modelReady, action: .readNow, perform: onRead)
            case .verifying:
                HStack(spacing: 12) { ProgressView(); Text(.modelVerifying) }
            case let .downloading(progress, isWaiting):
                let percent = Int(progress * 100)
                Text(isWaiting ? .modelWaiting(percent) : .modelDownloading(percent)).monospacedDigit()
                ProgressView(value: progress)
                Text(.modelBackgroundHint).font(.footnote).foregroundStyle(Color.muted)
                Button(.cancelDownload, action: installer.cancel)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
    }

    @ViewBuilder
    private func step(_ text: LocalizedStringResource, action: LocalizedStringResource, perform: @escaping () -> Void) -> some View {
        Text(text)
        Button(action, action: perform).glassButton(isProminent: true)
    }
}
