import CoreLocation
import KotlinRuntime
import ScannerCore
import UserNotifications

/// Lets iOS show the PINs when the user gets to a hotel, which works while the app is closed.
final class StayNotifier: KotlinBase, PlaceNotifier {
    /// iOS does not watch more places for one app.
    private static let maxPlaces = 20
    private let center = UNUserNotificationCenter.current()

    override init() {
        super.init()
    }

    func watch(reminders: [StayReminder]) {
        center.removeAllPendingNotificationRequests()
        for reminder in reminders.prefix(Self.maxPlaces) { center.add(reminder.request) }
    }
}

extension StayReminder {
    /// The number of the room is left out, because others may see the lock screen. The user may come back several times.
    var request: UNNotificationRequest {
        let content = UNMutableNotificationContent()
        content.title = title ?? String(localized: .stay)
        content.body = "\(String(localized: .pin)) \(stay.pins.joined(separator: ", ")) · \(stay.daysText)"
        content.sound = .default
        content.userInfo = [NotificationTaps.scanKey: scanId]
        let center = CLLocationCoordinate2D(latitude: place.point.latitude, longitude: place.point.longitude)
        let region = CLCircularRegion(center: center, radius: ScannerCore.stay.REMINDER_RADIUS, identifier: scanId)
        region.notifyOnExit = false
        return UNNotificationRequest(
            identifier: scanId, content: content, trigger: UNLocationNotificationTrigger(region: region, repeats: true)
        )
    }
}
