import Foundation
import Observation

/// The scan to open. The `page` is the one to show first, or nil for all of them.
struct OpenScan: Hashable {
    let id: String
    var page: Int?
}

/// What covers the start screen.
enum LibraryPlace: Hashable {
    case scans
    case directory(FindingKind)
    case scan(OpenScan)
}

@MainActor
@Observable
final class LibraryModel {
    let services: Services

    /// What to look for in all scans.
    var query = "" { didSet { updateSelection() } }

    /// The only kind of document to show. Nil for all.
    var kind: DocumentKind? { didSet { updateSelection() } }

    /// Nil while the scans are being loaded.
    private(set) var overview: Overview?

    /// The scans that fit the query and the kind, or nil while they are being loaded.
    private(set) var selection: ScanSelection?

    /// What happens to new pages.
    private(set) var importProgress: ImportProgress?
    var hasImportFailed = false
    var path: [LibraryPlace] = [] {
        didSet { if oldValue.contains(.scans), !path.contains(.scans) { showAll() } }
    }

    @ObservationIgnored private var scans: [Scan]?
    @ObservationIgnored private var selecting: Task<Void, Never>?

    init(services: Services) {
        self.services = services
    }

    func followScans() async {
        do {
            for try await scans in services.scanner.scans.scans.asAsyncSequence() {
                self.scans = scans
                updateSelection()
                overview = await Task.detached { scans.toOverview() }.value
            }
        } catch {}
    }

    func open(_ scan: OpenScan) {
        path.append(.scan(scan))
    }

    /// Shows the scans of a kind, or all of them.
    func showScans(of kind: DocumentKind?) {
        self.kind = kind
        path = [.scans]
    }

    func showDirectory(of kind: FindingKind) {
        path = [.directory(kind)]
    }

    /// Saves the pages as a new scan and opens it.
    func importPages(_ pages: NewPages) {
        Task { await importPages { pages } }
    }

    /// Makes a new scan out of photos and PDFs from another app.
    func importFiles(_ files: [URL]) {
        Task { await importPages { try NewPages(files: files.map { try $0.movedToNewPhotos() }) } }
    }

    /// Goes back to where the scan was opened.
    func delete(_ id: String) {
        path.removeLast()
        Task { try? await services.scanner.scans.delete(id: id) }
    }

    /// Goes back to the start, where the new scan is the first one.
    private func importPages(_ findPages: () throws -> NewPages) async {
        guard importProgress == nil else { return }
        showAll()
        path = []
        ScreenLock.hold(true)
        defer { ScreenLock.hold(false); importProgress = nil }
        do {
            let id = try await services.scanner.pageImporter.create(pages: findPages()) { progress in
                Task { @MainActor in self.importProgress = progress }
            }
            path = [.scan(OpenScan(id: id))]
        } catch {
            hasImportFailed = true
        }
    }

    private func showAll() {
        kind = nil
        query = ""
    }

    /// Only the latest choice counts.
    private func updateSelection() {
        guard let scans else { return }
        selecting?.cancel()
        selecting = Task { [kind, query] in
            let selection = await Task.detached { scans.select(kind: kind, query: query) }.value
            if !Task.isCancelled { self.selection = selection }
        }
    }
}
