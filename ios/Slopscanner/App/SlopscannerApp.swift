import SwiftUI
import UserNotifications

@main
struct SlopscannerApp: App {
    @Environment(\.scenePhase) private var phase
    @State private var library: LibraryModel
    private let services: Services
    private let notificationTaps: NotificationTaps

    init() {
        URL.deleteOldPhotos()
        let services = Services()
        self.services = services
        let library = LibraryModel(services: services)
        _library = State(initialValue: library)
        notificationTaps = NotificationTaps(onOpen: library.openIfPresent)
        UNUserNotificationCenter.current().delegate = notificationTaps
    }

    var body: some Scene {
        WindowGroup {
            LibraryView(library: library)
                .onOpenURL { $0.isFileURL ? library.importFiles([$0]) : library.importShared() }
        }
        .onChange(of: phase) {
            switch phase {
            case .active: enter()
            case .background: leave()
            default: break
            }
        }
        .backgroundTask(.urlSession(ModelInstaller.sessionId)) { [installer = services.installer] in
            await installer.waitForBackgroundEvents()
        }
    }

    private func enter() {
        library.importShared()
        services.refreshReminders()
    }

    private func leave() {
        services.freeMemory()
        URL.emptyInbox()
    }
}
