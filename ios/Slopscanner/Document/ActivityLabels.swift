import Foundation

/// What the screens need to know about the activity of the shared core.
extension Activity {
    /// The page that is being read fast.
    var fastPage: Int? {
        if case let .readingFast(reading) = sealedType() { Int(reading.value.page) } else { nil }
    }

    /// The page that the language model reads, and what it has written so far.
    var accurateReading: AccurateReading? {
        guard case let .readingAccurately(reading) = sealedType() else { return nil }
        return AccurateReading(page: Int(reading.value.page), text: reading.value.text)
    }

    var importProgress: ImportProgress? {
        if case let .importing(importing) = sealedType() { importing.value.progress } else { nil }
    }

    /// What the language model has written of the summary so far.
    var growingSummary: String? {
        if case let .summarizing(summarizing) = sealedType() { summarizing.value.progress.text } else { nil }
    }

    /// What the language model has written of the answer so far.
    var growingAnswer: String? {
        if case let .answering(answering) = sealedType() { answering.value.progress.text } else { nil }
    }

    /// Tells what is being done with which page or part. Nil for an import, which has a view of its own.
    func message(pageCount: Int) -> String? {
        switch sealedType() {
        case .idle, .importing: nil
        case let .readingFast(reading): String(localized: .readingFast).with(page: reading.value.page, of: pageCount)
        case let .summarizing(summarizing): summarizing.value.progress.message(.summarizing)
        case let .answering(answering): answering.value.progress.message(.answering)
        case let .findingEvents(finding): finding.value.progress.message(.findingEvents)
        case let .creatingPdf(creating): String(localized: .creatingPdf).with(page: creating.value.page, of: pageCount)
        case let .readingAccurately(reading):
            String(localized: reading.value.text.isEmpty ? .startingModel : .readingAccurately).with(page: reading.value.page, of: pageCount)
        }
    }
}

struct AccurateReading {
    let page: Int
    let text: String
}

private extension WritingProgress {
    /// What it is `writing` only applies once the language model has begun.
    func message(_ writing: LocalizedStringResource) -> String {
        let message = String(localized: text.isEmpty ? .startingModel : writing)
        return partCount == 1 ? message : message + " · " + String(localized: .partOf(Int(part) + 1, Int(partCount)))
    }
}

private extension String {
    func with(page: Int32, of pageCount: Int) -> String {
        pageCount == 1 ? self : self + " · " + String(localized: .pageOf(Int(page) + 1, pageCount))
    }
}
