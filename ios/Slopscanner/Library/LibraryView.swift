import SwiftUI

/// The start screen: all scans, a search for them and the two ways to add one.
struct LibraryView: View {
    @Bindable var library: LibraryModel
    @State private var source: PageSource?
    @State private var showsSettings = false

    var body: some View {
        NavigationStack(path: $library.path) {
            content
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Color.background)
                .navigationTitle(Text(verbatim: "Slopscanner"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { LibraryToolbar { showsSettings = true } }
                .safeAreaBar(edge: .bottom) { AddScanBar(source: $source).disabled(library.importProgress != nil) }
                .navigationDestination(for: OpenScan.self) { scan in
                    DocumentScreen(scan: scan, services: library.services) { library.delete(scan.id) }
                }
        }
        .sheet(isPresented: $showsSettings) { SettingsView(settings: library.services.scanner.settings) }
        .pageSource($source, onPages: library.importPages)
        .alert(.importFailed, isPresented: $library.hasImportFailed) {}
        .task { await library.followScans() }
    }

    @ViewBuilder
    private var content: some View {
        if let progress = library.importProgress {
            ImportView(progress: progress)
        } else if let selection = library.selection {
            ScanList(selection: selection, kind: $library.kind, isSearch: !library.query.isEmpty) { library.path = [$0] }
                .searchable(text: $library.query, placement: .navigationBarDrawer(displayMode: .always), prompt: Text(.searchHint))
        }
    }
}

private struct LibraryToolbar: ToolbarContent {
    let onSettings: () -> Void

    var body: some ToolbarContent {
        ToolbarItem(placement: .principal) {
            Label {
                Text(verbatim: "Slopscanner").fontWeight(.bold)
            } icon: {
                Image(systemName: "bookmark.fill").foregroundStyle(Color.highlight)
            }
            .labelStyle(.titleAndIcon)
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button(.settings, systemImage: "gearshape", action: onSettings)
        }
    }
}

private struct AddScanBar: View {
    @Binding var source: PageSource?

    var body: some View {
        ActionBar {
            Button(.gallery, systemImage: "photo.on.rectangle") { source = .photos }.buttonStyle(.glass)
            Button(.scan, systemImage: "document.viewfinder") { source = .camera }
                .glassButton(isProminent: true)
                .disabled(!PageSource.isCameraAvailable)
        }
    }
}
