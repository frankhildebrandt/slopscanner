import SwiftUI

@main
struct SlopscannerApp: App {
    @Environment(\.scenePhase) private var phase
    @State private var library: LibraryModel
    private let services: Services

    init() {
        URL.deleteOldPhotos()
        UISegmentedControl.appearance().apportionsSegmentWidthsByContent = true
        let services = Services()
        self.services = services
        _library = State(initialValue: LibraryModel(services: services))
    }

    var body: some Scene {
        WindowGroup {
            LibraryView(library: library)
                .onOpenURL { library.importFiles([$0]) }
        }
        .onChange(of: phase) { if phase == .background { leave() } }
        .backgroundTask(.urlSession(ModelInstaller.sessionId)) { }
    }

    private func leave() {
        services.freeMemory()
        URL.emptyInbox()
    }
}
