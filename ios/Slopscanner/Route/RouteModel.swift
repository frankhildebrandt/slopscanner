import Observation
import ScannerCore
import SwiftUI

/// Follows the search for a route on a page.
@MainActor
@Observable
final class RouteModel {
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

    /// Continues the line to a place that is given in shares of the width and height of the photo.
    func tap(_ place: CGPoint) {
        route.tap(place: ScannerCore.recognition.Corner(x: place.x, y: place.y))
    }

    /// Writes the route to a file. The notes and the title go into it.
    func write(title: String) async throws -> URL {
        let note = state.route?.fitsTrails == false ? String(localized: .routeUncertainNote) + " " : ""
        let texts = ScannerCore.route.GpxTexts(
            name: title, description: note + String(localized: .routeDisclaimer), gap: String(localized: .routeGap)
        )
        return try await route.export(name: ScannerCore.document.fileNameOf(title: title), texts: texts).url
    }
}
