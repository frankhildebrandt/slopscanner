import Foundation

private let secondsOfDay: TimeInterval = 86_400

extension Stay {
    /// The days of the stay in the language of the app, like 14.–17. März 2026.
    var daysText: String {
        guard let lastDay else { return String(localized: .stayFrom(firstDay.date.dayText)) }
        let first = firstDay.date
        let last = lastDay.date
        return first < last ? Date.IntervalFormatStyle(date: .abbreviated, time: .omitted, timeZone: .gmt).format(first..<last) : first.dayText
    }

    /// The last day on which there is a reminder.
    var endText: String { endsOn.date.dayText }
}

private extension CalendarDay {
    /// Midnight in Greenwich, because a day on a card has no time zone.
    var date: Date { Date(timeIntervalSince1970: TimeInterval(toEpochDays()) * secondsOfDay) }
}

private extension Date {
    var dayText: String { formatted(Date.FormatStyle(date: .abbreviated, time: .omitted, timeZone: .gmt)) }
}
