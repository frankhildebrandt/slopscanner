import ScannerCore
import Testing
import UserNotifications
@testable import Slopscanner

struct StayNotifierTests {
    private func reminder(until lastDay: CalendarDay?) -> StayReminder {
        let stay = Stay(
            pins: ["4711#", "1234"], hotel: "Hotel Adler", address: nil,
            firstDay: CalendarDay(year: 2026, month: 3, day: 14), lastDay: lastDay
        )
        let place = HotelPlace(query: "Adler", address: "Lindau", point: ScannerCore.route.GeoPoint(latitude: 47.5, longitude: 9.7))
        return StayReminder(scanId: "1700000000000", stay: stay, place: place)
    }

    @Test func aNotificationShowsThePinsAtEveryArrival() throws {
        let request = reminder(until: CalendarDay(year: 2026, month: 3, day: 17)).request
        #expect(request.content.title == "Hotel Adler")
        #expect(request.content.body.contains("PIN 4711#, 1234 · "))
        #expect(request.content.userInfo[NotificationTaps.scanKey] as? String == "1700000000000")
        let trigger = try #require(request.trigger as? UNLocationNotificationTrigger)
        #expect(trigger.repeats && trigger.region.notifyOnEntry && !trigger.region.notifyOnExit)
    }

    @Test func aHotelWithoutANameStillHasATitle() {
        let place = HotelPlace(query: "", address: nil, point: ScannerCore.route.GeoPoint(latitude: 47.5, longitude: 9.7))
        let day = CalendarDay(year: 2026, month: 3, day: 14)
        let stay = Stay(pins: ["4711"], hotel: nil, address: nil, firstDay: day, lastDay: nil)
        #expect(!StayReminder(scanId: "1", stay: stay, place: place).request.content.title.isEmpty)
    }

    @Test func theDaysDoNotDependOnTheTimeZone() {
        let days = reminder(until: CalendarDay(year: 2026, month: 3, day: 17)).stay.daysText
        #expect(days.contains("14") && days.contains("17") && days.contains("2026"))
        let start = reminder(until: nil).stay
        #expect(start.daysText.contains("14") && !start.daysText.contains("28"))
        #expect(start.endText.contains("28"))
    }
}
