import SwiftUI

@main
struct SlopscannerApp: App {
    @Environment(\.scenePhase) private var phase
    @State private var library: LibraryModel
    private let services: Services

    init() {
        URL.deleteOldPhotos()
        let services = Services()
        self.services = services
        _library = State(initialValue: LibraryModel(services: services))
    }

    var body: some Scene {
        WindowGroup {
            LibraryView(library: library)
                .onOpenURL { $0.isFileURL ? library.importFiles([$0]) : library.importShared() }
        }
        .onChange(of: phase) {
            switch phase {
            case .active: library.importShared()
            case .background: leave()
            default: break
            }
        }
        .backgroundTask(.urlSession(ModelInstaller.sessionId)) { }
    }

    private func leave() {
        services.freeMemory()
        URL.emptyInbox()
    }
}
