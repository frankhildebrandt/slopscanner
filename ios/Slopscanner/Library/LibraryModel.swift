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

    /// The tag that all shown scans have. Nil for all scans.
    var tag: DocumentTag? { didSet { updateSelection() } }

    /// Nil while the scans are being loaded.
    private(set) var overview: Overview?

    /// The scans that fit the query and the tag, or nil while they are being loaded.
    private(set) var selection: ScanSelection?

    /// What happens to new pages.
    private(set) var importProgress: ImportProgress?
    var hasImportFailed = false
    var path: [LibraryPlace] = [] {
        didSet { if oldValue.contains(.scans), !path.contains(.scans) { showAll() } }
    }

    @ObservationIgnored private var scans: [Scan]?
    @ObservationIgnored private var selecting: Task<Void, Never>?
    @ObservationIgnored private var importing: Task<Void, Never>?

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

    /// Opens a scan that may have been deleted since the user was notified about it.
    func openIfPresent(_ id: String) {
        Task {
            guard (try? await services.scanner.scans.find(id: id)) != nil else { return }
            path = [.scan(OpenScan(id: id))]
        }
    }

    /// Shows the scans with a tag, or all of them.
    func showScans(with tag: DocumentTag?) {
        self.tag = tag
        path = [.scans]
    }

    func showDirectory(of kind: FindingKind) {
        path = [.directory(kind)]
    }

    /// Saves the pages as a new scan and opens it.
    func importPages(_ pages: NewPages) {
        importPages { pages }
    }

    /// Makes a new scan out of photos and PDFs that another app has opened with this one. They are taken out of the
    /// inbox at once, because it may be emptied before their turn comes. A file that is gone makes the import fail.
    func importFiles(_ files: [URL]) {
        let photos = files.map { (try? $0.movedToNewPhotos()) ?? $0 }
        importPages { try NewPages(files: photos) }
    }

    /// Makes a new scan out of everything that was shared in one go.
    func importShared() {
        for share in SharedFolder.group?.shares ?? [] {
            guard let folder = try? share.movedToNewPhotos() else { continue }
            importPages { try NewPages(files: folder.sortedFiles()) }
        }
    }

    /// Goes back to where the scan was opened.
    func delete(_ id: String) {
        path.removeLast()
        Task { try? await services.scanner.scans.delete(id: id) }
    }

    /// Waits for earlier pages, so that none get lost.
    private func importPages(_ findPages: @escaping () throws -> NewPages) {
        importing = Task { [importing] in
            await importing?.value
            await createScan(findPages)
        }
    }

    /// Goes back to the start, where the new scan is the first one.
    private func createScan(_ findPages: () throws -> NewPages) async {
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
        tag = nil
        query = ""
    }

    /// Only the latest choice counts.
    private func updateSelection() {
        guard let scans else { return }
        selecting?.cancel()
        selecting = Task { [tag, query] in
            let selection = await Task.detached { scans.select(tag: tag, query: query) }.value
            if !Task.isCancelled { self.selection = selection }
        }
    }
}
