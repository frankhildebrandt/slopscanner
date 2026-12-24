import Foundation
import Observation
import ScannerCore

/// What an open page shows.
enum PageTab: CaseIterable {
    case photo
    case text
    case rebuilt
}

/// Keeps a document open and follows it. What the user looks at is kept here, too, because both screens share it.
@MainActor
@Observable
final class DocumentModel {
    let installer: ModelInstaller
    private(set) var state: DocumentState
    var isPageOpen = false
    var openPage = 0
    var tab = PageTab.photo
    var isEditing = false
    var comparedPlace: BlockPlace?
    var pageForModel: Int?
    var markedPages: Set<FilePath> = []

    @ObservationIgnored private let session: DocumentSession
    @ObservationIgnored private var following: Task<Void, Never>?

    var document: OpenDocument { session.document }

    init(scan: OpenScan, services: Services) {
        installer = services.installer
        session = DocumentSession(scanId: scan.id, scanner: services.scanner)
        state = session.document.state.value
        if let page = scan.page { show(page: page, tab: .photo) }
        follow()
    }

    /// Everything but the saving of changes ends with the document.
    func close() {
        following?.cancel()
        session.close()
        ScreenLock.hold(false)
    }

    func show(page: Int, tab: PageTab, isEditing: Bool = false) {
        openPage = page
        self.tab = tab
        self.isEditing = isEditing
        isPageOpen = true
    }

    func compare(_ place: BlockPlace) {
        if state.isIdle { comparedPlace = place }
    }

    /// Asks for the language model first if it is not there yet.
    func readAccurately(_ page: Int) {
        if installer.state == .ready { document.readAccurately(page: Int32(page)) } else { pageForModel = page }
    }

    private func follow() {
        let states = document.state.asAsyncSequence()
        following = Task { [weak self] in
            do {
                for try await state in states { self?.update(state) }
            } catch {}
        }
    }

    private func update(_ newState: DocumentState) {
        state = newState
        ScreenLock.hold(!newState.isIdle)
        if openPage >= newState.pages.count { openPage = max(0, newState.pages.count - 1) }
    }
}
