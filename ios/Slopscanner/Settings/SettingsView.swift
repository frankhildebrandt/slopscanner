import SwiftUI

/// What applies to the whole app and not just to one scan.
struct SettingsView: View {
    let scanner: Scanner
    @State private var compressesPhotos: Bool
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL

    init(scanner: Scanner) {
        self.scanner = scanner
        compressesPhotos = scanner.settings.compressesPhotos
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Toggle(.compressPhotos, isOn: $compressesPhotos)
                } footer: {
                    Text(.compressPhotosNote)
                }
                StorageSection(compressor: scanner.photoCompressor)
                Button(.language, systemImage: "globe") { openURL(URL(string: UIApplication.openSettingsURLString)!) }
            }
            .navigationTitle(Text(.settings))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { Button(role: .close) { dismiss() } }
            .onChange(of: compressesPhotos) { scanner.settings.compressesPhotos = compressesPhotos }
        }
    }
}
