import CoreLocation
import UserNotifications

/// Asks for what a reminder near a hotel needs: notifications, and the exact location while the app is in use. iOS then
/// watches the place itself, so the app never gets to know the location in the background.
@MainActor
final class ReminderAccess: NSObject {
    private let manager = CLLocationManager()
    private let center = UNUserNotificationCenter.current()
    private var waiting: CheckedContinuation<Void, Never>?

    /// Shows the questions of iOS that have not been answered yet. Returns whether everything is allowed.
    func ask() async -> Bool {
        guard (try? await center.requestAuthorization(options: [.alert, .sound])) == true else { return false }
        if manager.authorizationStatus == .notDetermined {
            await withCheckedContinuation { continuation in
                waiting = continuation
                manager.delegate = self
                manager.requestWhenInUseAuthorization()
            }
        }
        return await isAllowed()
    }

    func isAllowed() async -> Bool {
        let locationStatus = manager.authorizationStatus
        guard locationStatus == .authorizedWhenInUse || locationStatus == .authorizedAlways,
              manager.accuracyAuthorization == .fullAccuracy else { return false }
        return await center.notificationSettings().authorizationStatus == .authorized
    }
}

extension ReminderAccess: @preconcurrency CLLocationManagerDelegate {
    /// Is also called once before the user has answered.
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        guard manager.authorizationStatus != .notDetermined else { return }
        waiting?.resume()
        waiting = nil
    }
}
