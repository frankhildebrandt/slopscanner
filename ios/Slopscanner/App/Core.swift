import ScannerCore
import UIKit

/// The names of the shared Kotlin core as the rest of the app uses them. No other file has to know its packages.
typealias Activity = ScannerCore.session.Activity
typealias BlockPlace = ScannerCore.document.BlockPlace
typealias CalendarDay = ExportedKotlinPackages.kotlinx.datetime.LocalDate
typealias CameraView = ScannerCore.capture.CameraView
typealias CaptureGuide = ScannerCore.capture.CaptureGuide
typealias CaptureHint = ScannerCore.capture.Hint
typealias CaptureMode = ScannerCore.capture.CaptureMode
typealias Comparison = ScannerCore.session.Comparison
typealias CompressionState = ScannerCore.storage.CompressionState
typealias Contact = ScannerCore.contact.Contact
typealias ContactAddress = ScannerCore.contact.ContactAddress
typealias ContactPhone = ScannerCore.contact.ContactPhone
typealias DirectoryEntry = ScannerCore.storage.DirectoryEntry
typealias DirectorySection = ScannerCore.storage.DirectorySection
typealias DocumentPage = ScannerCore.session.DocumentPage
typealias DocumentSession = ScannerCore.session.DocumentSession
typealias DocumentState = ScannerCore.session.DocumentState
typealias DocumentTag = ScannerCore.document.DocumentTag
typealias Event = ScannerCore.event.Event
typealias Excerpt = ScannerCore.storage.Excerpt
typealias ExportFormat = ScannerCore.export.ExportFormat
typealias FilePath = ExportedKotlinPackages.okio.Path
typealias Finding = ScannerCore.finding.Finding
typealias FindingKind = ScannerCore.finding.FindingKind
typealias Fold = ScannerCore.page.Fold
typealias FoundRoute = ScannerCore.route.FoundRoute
typealias Guidance = ScannerCore.capture.Guidance
typealias HotelPlace = ScannerCore.stay.HotelPlace
typealias ImportProgress = ScannerCore.storage.ImportProgress
typealias LinePlace = ScannerCore.recognition.LinePlace
typealias NewPages = ScannerCore.storage.NewPages
typealias Notice = ScannerCore.session.Notice
typealias OpenDocument = ScannerCore.session.OpenDocument
typealias OpenReminder = ScannerCore.stay.OpenReminder
typealias OpenRoute = ScannerCore.route.OpenRoute
typealias Overview = ScannerCore.storage.Overview
typealias PageFormat = ScannerCore.page.PageFormat
typealias PageLook = ScannerCore.page.PageLook
typealias PageStyle = ScannerCore.page.PageStyle
typealias PhotoCompressor = ScannerCore.storage.PhotoCompressor
typealias PlaceNotifier = ScannerCore.stay.PlaceNotifier
typealias Preparation = ScannerCore.page.Preparation
typealias PreparationStep = ScannerCore.page.PreparationStep
typealias ReminderFailure = ScannerCore.stay.ReminderFailure
typealias ReminderState = ScannerCore.stay.ReminderState
typealias RouteFailure = ScannerCore.route.RouteFailure
typealias RouteProgress = ScannerCore.route.RouteProgress
typealias RouteState = ScannerCore.route.RouteState
typealias SavedCode = ScannerCore.storage.SavedCode
typealias Scan = ScannerCore.storage.Scan
typealias ScanMatch = ScannerCore.storage.ScanMatch
typealias ScanSelection = ScannerCore.storage.ScanSelection
typealias Scanner = ScannerCore.session.Scanner
typealias ScannerSettings = ScannerCore.storage.Settings
typealias Sheet = ScannerCore.page.Sheet
typealias ShiftGrid = ScannerCore.page.ShiftGrid
typealias Stay = ScannerCore.stay.Stay
typealias StayReminder = ScannerCore.stay.StayReminder
typealias TagCount = ScannerCore.storage.TagCount
typealias Transcriber = ScannerCore.recognition.Transcriber
typealias WritingProgress = ScannerCore.summary.WritingProgress

extension FilePath {
    var url: URL { URL(filePath: description) }
}

extension ScannerCore.page.Photo {
    var image: UIImage { ScannerCore.page.toImage(self) }
}

extension CameraView {
    /// The `image` is not longer than `maxEdge`, and the time is given in seconds of any clock.
    convenience init(image: UIImage, time: TimeInterval, light: Double, isFocused: Bool, isAtNearLimit: Bool) {
        self.init(
            picture: ScannerCore.capture.toPicture(image), millis: Int64(time * 1000),
            light: light, isFocused: isFocused, isAtNearLimit: isAtNearLimit
        )
    }

    static var maxEdge: CGFloat { CGFloat(ScannerCore.capture.PICTURE_EDGE) }

    /// The seconds between two pictures.
    static var interval: TimeInterval { TimeInterval(ScannerCore.capture.PICTURE_MILLIS) / 1000 }
}

extension [Scan] {
    /// Finds the scans with a tag that fit the query.
    func select(tag: DocumentTag?, query: String) -> ScanSelection {
        ScannerCore.storage.select(self, tag: tag, query: query)
    }

    func toOverview() -> Overview {
        ScannerCore.storage.toOverview(self)
    }
}

extension ScanSelection {
    /// The tags to choose from. Reading `tags` itself crashes here and below, see `tagNames` in the shared core.
    var availableTags: [DocumentTag] { ScannerCore.storage.getTagNames(self).compactMap { DocumentTag($0) } }
}

extension Scan {
    var tagList: [DocumentTag] { ScannerCore.storage.getTagNames(self).compactMap { DocumentTag($0) } }
}

extension DocumentState {
    var tagList: [DocumentTag] { ScannerCore.storage.getTagNames(self).compactMap { DocumentTag($0) } }
}

extension OpenDocument {
    static var maxQuestionLength: Int { Int(ScannerCore.summary.MAX_QUESTION_LENGTH) }
}

extension NewPages {
    /// Photos that may show a table around the page, or scans that show `isCropped` paper only.
    convenience init(photos: [URL], isCropped: Bool) {
        let sources = photos.map { ScannerCore.recognition.PhotoSource(address: $0.path(percentEncoded: false), page: nil) }
        self.init(photos: sources, isCropped: isCropped, splitting: ScannerCore.page.Splitting.Automatic.shared)
    }

    /// Takes PDFs apart into their pages, which show nothing but paper. Fails if one of them is broken or protected.
    convenience init(files: [URL]) throws {
        let pdfs = Set(files.filter { $0.pathExtension.lowercased() == "pdf" })
        let sources = try files.flatMap { file in
            let path = file.path(percentEncoded: false)
            return pdfs.contains(file) ? try ScannerCore.recognition.findPdfPages(path: path)
                : [ScannerCore.recognition.PhotoSource(address: path, page: nil)]
        }
        self.init(photos: sources, isCropped: pdfs.count == files.count, splitting: ScannerCore.page.Splitting.Automatic.shared)
    }
}
