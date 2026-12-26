import UserNotifications

/// Opens the scan that a notification is about, and shows notifications even while the app is open.
final class NotificationTaps: NSObject, UNUserNotificationCenterDelegate {
    static let scanKey = "scan"
    private let onOpen: @MainActor (_ scanId: String) -> Void

    init(onOpen: @escaping @MainActor (_ scanId: String) -> Void) {
        self.onOpen = onOpen
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }

    /// Not `async`, because UIKit ends the app when the completion handler is not called on the main thread.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let id = response.notification.request.content.userInfo[Self.scanKey] as? String {
            MainActor.assumeIsolated { onOpen(id) }
        }
        completionHandler()
    }
}
