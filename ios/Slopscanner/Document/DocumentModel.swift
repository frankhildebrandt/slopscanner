import Foundation
import Observation
import ScannerCore

/// The ways to look at the whole document.
enum DocumentTab: CaseIterable {
    case pages
    case text
    case rebuilt

    var label: LocalizedStringResource {
        switch self {
        case .pages: .tabPages
        case .text: .tabText
        case .rebuilt: .tabRebuilt
        }
    }
}

/// What can be opened from the overview.
enum DocumentDestination: Hashable {
    case page
    case findings
    case events
    case summary
    case question
}

/// What an open page looks like: cleaned up or set again.
enum PageImage {
    case scan
    case rebuilt

    var label: LocalizedStringResource { self == .scan ? .versionScan : .tabRebuilt }
}

/// Keeps a document open and follows it. What the user looks at is kept here, too, because both screens share it.
@MainActor
@Observable
final class DocumentModel {
    let installer: ModelInstaller
    private(set) var state: DocumentState
    let text = HtmlPage()
    var tab = DocumentTab.pages
    var destination: DocumentDestination?
    var openPage = 0
    var image = PageImage.scan
    var isEditing = false
    var isArranging = false
    var findsRoute = false
    private(set) var route: RouteModel?
    var comparedPlace: BlockPlace?
    var savedContact: Contact?
    var pageForModel: Int?
    var markedPages: Set<FilePath> = []

    @ObservationIgnored private(set) lazy var reminder = ReminderModel(reminder: document.openReminder())
    @ObservationIgnored private let session: DocumentSession
    @ObservationIgnored private var following: Task<Void, Never>?

    var document: OpenDocument { session.document }

    init(scan: OpenScan, services: Services) {
        installer = services.installer
        session = DocumentSession(scanId: scan.id, scanner: services.scanner)
        state = session.document.state.value
        if let page = scan.page { show(page: page) }
        follow()
    }

    /// Everything but the saving of changes ends with the document.
    func close() {
        following?.cancel()
        session.close()
        ScreenLock.hold(false)
    }

    func show(page: Int, as image: PageImage = .scan) {
        openPage = page
        self.image = image
        isArranging = false
        destination = .page
    }

    func edit(page: Int) {
        guard state.isIdle else { return }
        openPage = page
        isEditing = true
    }

    /// Keeps the last search for a route, so that nothing has to be tapped again if the user comes back to its page.
    func findRoute() {
        let page = state.pages[openPage]
        if route?.file != page.original { route = RouteModel(route: document.openRoute(page: page)) }
        findsRoute = true
    }

    /// Shows the route that was saved with a page, whatever has been tapped there since.
    func showRoute(on page: DocumentPage) {
        route = RouteModel(route: document.openRoute(page: page))
        findsRoute = true
    }

    func compare(_ place: BlockPlace) {
        if state.isIdle { comparedPlace = place }
    }

    /// Shows the text of the page while it is being written. Asks for the language model first if it is not there yet.
    func readAccurately(_ page: Int) {
        guard installer.state == .ready else { return pageForModel = page }
        document.readAccurately(page: Int32(page))
        tab = .text
        destination = nil
    }

    var isSummaryOutdated: Bool { state.isSummaryOutdated(language: String(localized: .promptLanguage)) }

    func summarize() {
        document.summarize(language: String(localized: .promptLanguage))
    }

    func ask(_ question: String) {
        document.ask(question: question, language: String(localized: .promptLanguage))
    }

    func findEvents() {
        document.findEvents(language: String(localized: .promptLanguage))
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
        openPage = Int(newState.openPage(index: Int32(openPage)))
    }
}
