import SwiftUI

/// Explains the one-time model download, shows its progress and offers to read once it is done.
struct ModelSheet: View {
    let installer: ModelInstaller
    let onRead: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(.readAccurately).font(.title2)
            if installer.state == .ready {
                Text(.modelReady)
                Button(.readNow, action: onRead).glassButton(isProminent: true)
            } else {
                ModelDownload(installer: installer, reason: .modelMissing)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
    }
}

/// The way to the language model until it is ready. The reason tells what it is needed for.
struct ModelDownload: View {
    let installer: ModelInstaller
    let reason: LocalizedStringResource

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            switch installer.state {
            case .missing: start(reason, action: .modelDownload)
            case .failed: start(.modelFailed, action: .retry)
            case .verifying:
                HStack(spacing: 12) { ProgressView(); Text(.modelVerifying) }
            case let .downloading(progress, isWaiting):
                let percent = Int(progress * 100)
                Text(isWaiting ? .modelWaiting(percent) : .modelDownloading(percent)).monospacedDigit()
                ProgressView(value: progress)
                Text(.modelBackgroundHint).font(.footnote).foregroundStyle(Color.muted)
                Button(.cancelDownload, action: installer.cancel)
            case .ready: EmptyView()
            }
        }
    }

    @ViewBuilder
    private func start(_ text: LocalizedStringResource, action: LocalizedStringResource) -> some View {
        Text(text)
        Button(action, action: installer.start).glassButton(isProminent: true)
    }
}
