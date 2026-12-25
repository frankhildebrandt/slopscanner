import Observation
import ScannerCore
import SwiftUI

enum ExportChoice {
    case file(ExportFormat)
    case formattedPdf
    case copiedText
}

/// Writes the document to a file and hands it to the share sheet.
@MainActor
@Observable
final class DocumentExporter {
    fileprivate var file: ExportedFile?
    fileprivate var hasFailed = false

    func export(_ choice: ExportChoice, of document: OpenDocument, state: DocumentState) {
        let name = ScannerCore.document.fileNameOf(title: state.displayTitle)
        switch choice {
        case let .file(format): share { try await document.export(name: name, format: format).url }
        case .formattedPdf: share { try await FormattedPdf().write(state.markdown, on: state.paperFormat, name: name) }
        case .copiedText: UIPasteboard.general.string = state.markdown
        }
    }

    /// Writes any file and hands it to the share sheet.
    func share(_ write: @escaping () async throws -> URL) {
        Task {
            do { file = ExportedFile(url: try await write()) } catch { hasFailed = true }
        }
    }
}

private struct ExportedFile: Identifiable {
    let id = UUID()
    let url: URL
}

extension View {
    /// Shows what the exporter has written, or that it did not work.
    func exportedFile(from exporter: DocumentExporter) -> some View {
        modifier(ExportedFileSheet(exporter: exporter))
    }
}

private struct ExportedFileSheet: ViewModifier {
    @Bindable var exporter: DocumentExporter

    func body(content: Content) -> some View {
        content
            .sheet(item: $exporter.file) { ShareSheet(file: $0.url).presentationDetents([.medium, .large]).ignoresSafeArea() }
            .alert(.exportFailed, isPresented: $exporter.hasFailed) {}
    }
}

private struct ShareSheet: UIViewControllerRepresentable {
    let file: URL

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [file], applicationActivities: nil)
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
