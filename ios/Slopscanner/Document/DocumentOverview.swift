import SwiftUI

private enum OverviewTab {
    case pages
    case text
}

/// Shows the whole document, either all pages or the text from beginning to end.
struct DocumentOverview: View {
    @Bindable var model: DocumentModel
    let onDelete: () -> Void
    @State private var tab = OverviewTab.pages
    @State private var textOffset: CGFloat = 0
    @State private var isExporting = false
    @State private var exporter = DocumentExporter()

    var body: some View {
        VStack(spacing: 0) {
            Picker(selection: $tab) {
                Text(.tabPages).tag(OverviewTab.pages)
                Text(.tabText).tag(OverviewTab.text)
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
            switch tab {
            case .pages: PageGrid(model: model)
            case .text: DocumentText(model: model, offset: $textOffset)
            }
        }
    }

    private func export(_ choice: ExportChoice) {
        exporter.export(choice, of: model.document, state: model.state)
    }
}
