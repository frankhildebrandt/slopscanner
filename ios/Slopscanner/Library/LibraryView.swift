import SwiftUI

/// Everything outside of an open scan, with a search and the two ways to add a scan always at hand.
struct LibraryView: View {
    @Bindable var library: LibraryModel
    @State private var source: PageSource?
    @State private var showsSettings = false

    var body: some View {
        NavigationStack(path: $library.path) {
            screen { start }
                .navigationTitle(Text(verbatim: "Slopscanner"))
                .toolbar { LibraryToolbar { showsSettings = true } }
                .navigationDestination(for: LibraryPlace.self, destination: destination)
        }
        .sheet(isPresented: $showsSettings) { SettingsView(settings: library.services.scanner.settings) }
        .pageSource($source, onPages: library.importPages)
        .alert(.importFailed, isPresented: $library.hasImportFailed) {}
        .task { await library.followScans() }
    }

    @ViewBuilder
    private var start: some View {
        if let progress = library.importProgress {
            ImportView(progress: progress)
        } else if let overview = library.overview {
            ZStack { if library.query.isEmpty { StartView(overview: overview, library: library) } else { scans } }
                .scanSearch($library.query)
        }
    }

    @ViewBuilder
    private var scans: some View {
        if let selection = library.selection {
            ScanList(selection: selection, tag: $library.tag, isSearch: !library.query.isEmpty, onOpen: library.open)
        }
    }

    @ViewBuilder
    private func destination(_ place: LibraryPlace) -> some View {
        switch place {
        case .scans:
            screen { scans.scanSearch($library.query) }.navigationTitle(Text(.allScans))
        case .directory(let kind):
            screen { DirectoryList(entries: library.overview?.entriesOf(kind: kind) ?? []) { library.open(OpenScan(id: $0)) } }
                .navigationTitle(Text(kind.label))
        case .scan(let scan):
            DocumentScreen(scan: scan, services: library.services) { library.delete(scan.id) }
        }
    }

    private func screen(@ViewBuilder _ content: () -> some View) -> some View {
        content()
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.background)
            .navigationBarTitleDisplayMode(.inline)
            .safeAreaBar(edge: .bottom) { AddScanBar(source: $source).disabled(library.importProgress != nil) }
    }
}

private extension View {
    func scanSearch(_ query: Binding<String>) -> some View {
        searchable(text: query, placement: .navigationBarDrawer(displayMode: .always), prompt: Text(.searchHint))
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
