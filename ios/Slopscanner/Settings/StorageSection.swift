import ScannerCore
import SwiftUI

/// Shows how much space the documents take and lets the user compress the photos of older ones.
struct StorageSection: View {
    let compressor: PhotoCompressor
    @State private var state: CompressionState?
    @State private var minDays: Int32 = 30
    @State private var isAsking = false

    var body: some View {
        Section {
            LabeledContent(.documents) {
                if let bytes = state?.use?.bytes { Text(bytes, format: .byteCount(style: .file)) } else { ProgressView() }
            }
            Picker(.ageChoice, selection: $minDays) {
                ForEach(ScannerCore.storage.DOCUMENT_AGES, id: \.self) { Text(label(ofAge: $0)) }
            }
            .disabled(isRunning)
            Button(label) { isAsking = true }.disabled(count == 0 || isRunning)
        } header: {
            Text(.storage)
        } footer: {
            if state?.hasFailed == true { Text(.compressFailed).foregroundStyle(.red) }
        }
        .task { await follow() }
        .alert(.compressTitle, isPresented: $isAsking) {
            Button(.compress, role: .destructive) { compressor.compress(minDays: minDays) }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.compressDescription)
        }
    }

    private var isRunning: Bool { state?.isRunning == true }

    private var count: Int { Int(state?.use?.countCompressible(minDays: minDays) ?? 0) }

    /// What the button does, or how far that is.
    private var label: LocalizedStringResource {
        if let state, state.isRunning { return .compressRemaining(Int(state.remaining)) }
        return count > 0 ? .compressDocuments(count) : .compressNothing
    }

    private func label(ofAge days: Int32) -> LocalizedStringResource {
        days == 0 ? .ageAll : .ageOlder(Int(days))
    }

    private func follow() async {
        compressor.measure()
        do {
            for try await state in compressor.state.asAsyncSequence() { self.state = state }
        } catch {}
    }
}
