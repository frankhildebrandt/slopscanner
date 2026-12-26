import Observation
import ScannerCore
import SwiftUI

/// Follows the search for a route on a page.
@MainActor
@Observable
final class RouteModel: Identifiable {
    private(set) var state: RouteState
    @ObservationIgnored let route: OpenRoute
    @ObservationIgnored private var following: Task<Void, Never>?

    var file: FilePath { route.file }

    init(route: OpenRoute) {
        self.route = route
        state = route.state.value
        let states = route.state.asAsyncSequence()
        following = Task { [weak self] in
            do {
                for try await state in states { self?.state = state }
            } catch {}
        }
    }

    deinit { following?.cancel() }

    /// Marks a place on the line or a landmark, in shares of the width and height of the photo.
    func tap(_ place: CGPoint) {
        route.tap(place: ScannerCore.recognition.Corner(x: place.x, y: place.y))
    }

    /// Writes the route to a file. The notes and the title go into it.
    func write(title: String) async throws -> URL {
        var notes = [String]()
        if let result = state.route {
            if !result.geometryMatches { notes.append(String(localized: .routeUncertainNote)) }
            notes.append(String(localized: result.dataDate))
            notes.append(String(localized: .routeDataNote))
        }
        notes.append(String(localized: .routeDisclaimer))
        let texts = ScannerCore.route.GpxTexts(
            name: title, description: notes.joined(separator: " "), gap: String(localized: .routeGap), trails: trailLabels
        )
        return try await route.export(name: ScannerCore.document.fileNameOf(title: title), texts: texts).url
    }
}
