import Foundation

extension Event: @retroactive Identifiable {
    public var id: String { description }
}

extension Event {
    var start: Date { Date(timeIntervalSince1970: TimeInterval(startsAt.epochSeconds)) }

    /// Whole days end at midnight in the core, but that moment already belongs to the next day here.
    var lastMoment: Date? {
        endsAt.map { Date(timeIntervalSince1970: TimeInterval($0.epochSeconds) - (isAllDay ? 1 : 0)) }
    }

    /// The days, and the times if they are known.
    var time: String {
        let formatter = DateIntervalFormatter()
        formatter.dateTemplate = isAllDay ? "EEEdMMMyyyy" : "EEEdMMMyyyyjjmm"
        return formatter.string(from: start, to: lastMoment ?? start)
    }

    /// The day and the title in a few words.
    var summary: String { start.formatted(.dateTime.day().month()) + ": " + title }
}
