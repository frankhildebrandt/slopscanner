import SwiftUI

private enum OverviewTab: CaseIterable {
    case pages
    case text
    case rebuilt
    case findings
    case summary

    var label: LocalizedStringResource {
        switch self {
        case .pages: .tabPages
        case .text: .tabText
        case .rebuilt: .tabRebuilt
        case .findings: .tabFindings
        case .summary: .tabSummary
        }
    }
}

/// Shows the whole document: all pages, the text from beginning to end, how it looks set again, what can be done with
/// it, or a summary.
struct DocumentOverview: View {
    @Bindable var model: DocumentModel
    let onDelete: () -> Void
    @State private var tab = OverviewTab.pages
    @State private var text = HtmlPage()
    @State private var isExporting = false
    @State private var exporter = DocumentExporter()

    var body: some View {
        VStack(spacing: 0) {
            Picker(selection: $tab) {
                ForEach(OverviewTab.allCases, id: \.self) { Text($0.label) }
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
            case .text: DocumentText(model: model, text: text)
            case .rebuilt: DocumentRebuilt(model: model)
            case .findings: FindingsList(state: model.state)
            case .summary: DocumentSummary(model: model)
            }
        }
    }

    private func export(_ choice: ExportChoice) {
        exporter.export(choice, of: model.document, state: model.state)
    }
}
