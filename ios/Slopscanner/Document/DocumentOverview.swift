import SwiftUI

/// Shows the whole document: its pages and what is known about it, the text from beginning to end, or how it looks set again.
struct DocumentOverview: View {
    @Bindable var model: DocumentModel
    let onDelete: () -> Void
    @State private var isExporting = false
    @State private var exporter = DocumentExporter()

    var body: some View {
        VStack(spacing: 0) {
            Picker(selection: $model.tab) {
                ForEach(DocumentTab.allCases, id: \.self) { Text($0.label) }
            } label: { EmptyView() }
            .pickerStyle(.segmented)
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            ActivityBar(state: model.state)
            content.frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .navigationTitle(Text(verbatim: model.state.displayTitle))
        .toolbar { ToolbarItem(placement: .topBarTrailing) { DocumentMenu(model: model, onDelete: onDelete) } }
        .safeAreaBar(edge: .bottom) {
            DocumentActionBar(model: model) {
                Button(.export, systemImage: "square.and.arrow.down") { isExporting = true }.buttonStyle(.glass)
                Button(.sharePdf, systemImage: "square.and.arrow.up") { export(.file(.ORIGINAL_PDF)) }.glassButton(isProminent: true)
            }
        }
        .sheet(isPresented: $isExporting) { ExportSheet(onExport: export) }
        .exportedFile(from: exporter)
    }

    @ViewBuilder
    private var content: some View {
        if let progress = model.state.activity.importProgress {
            ImportView(progress: progress)
        } else {
            switch model.tab {
            case .pages: pages
            case .text: DocumentText(model: model)
            case .rebuilt: DocumentRebuilt(model: model)
            }
        }
    }

    /// The pages first, and below them what is known about the document. Nothing is there before the pages have been loaded.
    private var pages: some View {
        ScrollView {
            if !model.state.pages.isEmpty {
                VStack(spacing: 12) {
                    PageStripHeader(model: model)
                    PageStrip(model: model)
                    SectionList(model: model).padding(.horizontal, 16)
                }
                .padding(.vertical, 8)
            }
        }
    }

    private func export(_ choice: ExportChoice) {
        exporter.export(choice, of: model.document, state: model.state)
    }
}
