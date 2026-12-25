import SwiftUI

/// What applies to the whole app and not just to one scan.
struct SettingsView: View {
    let settings: ScannerSettings
    @State private var quality: PhotoQuality
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL

    init(settings: ScannerSettings) {
        self.settings = settings
        quality = settings.photoQuality
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Picker(.savePhotos, selection: $quality) {
                        ForEach(PhotoQuality.allCases, id: \.self) { QualityLabel(quality: $0) }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                } header: {
                    Text(.savePhotos)
                } footer: {
                    Text(.qualityScope)
                }
                Button(.language, systemImage: "globe") { openURL(URL(string: UIApplication.openSettingsURLString)!) }
            }
            .navigationTitle(Text(.settings))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(role: .close) { dismiss() } }
            .onChange(of: quality) { settings.photoQuality = quality }
        }
    }
}

private struct QualityLabel: View {
    let quality: PhotoQuality

    var body: some View {
        VStack(alignment: .leading) {
            Text(quality.label)
            Text(quality.note).font(.footnote).foregroundStyle(.secondary)
        }
    }
}
