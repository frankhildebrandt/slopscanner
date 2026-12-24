import Foundation
import Observation

/// The scan to open. The `page` is the one to show first, or nil for all of them.
struct OpenScan: Hashable {
    let id: String
    var page: Int?
}

@MainActor
@Observable
final class LibraryModel {
    let services: Services

    /// What to look for in all scans.
    var query = "" { didSet { updateSelection() } }

    /// The only kind of document to show. Nil for all.
    var kind: DocumentKind? { didSet { updateSelection() } }

    /// The scans that fit the query and the kind, or nil while they are being loaded.
    private(set) var selection: ScanSelection?

    /// What happens to new pages.
    private(set) var importProgress: ImportProgress?
    var hasImportFailed = false
    var path: [OpenScan] = []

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
            }
        } catch {}
    }

    /// Saves the pages as a new scan and opens it.
    func importPages(_ pages: NewPages) {
        Task { await importPages { pages } }
    }

    /// Makes a new scan out of photos and PDFs from another app.
    func importFiles(_ files: [URL]) {
        Task { await importPages { try NewPages(files: files.map { try $0.movedToNewPhotos() }) } }
    }

    func delete(_ id: String) {
        path = []
        Task { try? await services.scanner.scans.delete(id: id) }
    }

    /// Shows all kinds again, so that the new scan is not hidden afterwards.
    private func importPages(_ findPages: () throws -> NewPages) async {
        guard importProgress == nil else { return }
        kind = nil
        path = []
        ScreenLock.hold(true)
        defer { ScreenLock.hold(false); importProgress = nil }
        do {
            let id = try await services.scanner.pageImporter.create(pages: findPages()) { progress in
                Task { @MainActor in self.importProgress = progress }
            }
            path = [OpenScan(id: id)]
        } catch {
            hasImportFailed = true
        }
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
