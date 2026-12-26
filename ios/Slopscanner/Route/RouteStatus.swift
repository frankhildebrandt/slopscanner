import ScannerCore
import SwiftUI

/// Tells what to do next, what is being done or what was found. It is always as high as its longer texts, so that the photo
/// below does not move while the user taps.
struct RouteStatus: View {
    let state: RouteState
    @ScaledMetric(relativeTo: .subheadline) private var usualHeight: CGFloat = 120

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let progress = state.progress {
                working(progress.message)
            } else if let route = state.route {
                RouteResult(route: route)
            } else if state.isTracing {
                working(.routeTracing)
            } else if state.needsTaps {
                Text(.routeHint)
            } else {
                if let failure = state.failure { Text(failure.message).fontWeight(.semibold).foregroundStyle(.red) }
                Text(.routeCheckLine)
                Text(.routeSends(searchesPerDay)).font(.footnote).foregroundStyle(Color.muted)
            }
        }
        .font(.subheadline)
        .frame(maxWidth: .infinity, minHeight: usualHeight, alignment: .topLeading)
    }

    private func working(_ message: LocalizedStringResource) -> some View {
        HStack(spacing: 12) {
            ProgressView()
            Text(message).fontWeight(.medium).monospacedDigit()
        }
    }
}

/// What was found and how well it fits.
private struct RouteResult: View {
    let route: FoundRoute

    var body: some View {
        if route.fitsTrails {
            Text(route.result).font(.headline)
        } else {
            Text(route.result).font(.headline).foregroundStyle(.red)
            Text(.routeUncertainNote)
        }
        if !route.gaps.isEmpty { Text(.routeGaps(route.gaps.count)).foregroundStyle(RoutePhoto.gapColor) }
        Text(.routeCheckResult)
    }
}

extension FoundRoute {
    /// Tells how long the route is and how well it fits the known trails.
    var result: LocalizedStringResource {
        let length = Measurement(value: meters / 1000, unit: UnitLength.kilometers)
            .formatted(.measurement(width: .abbreviated, usage: .asProvided, numberFormatStyle: .number.precision(.fractionLength(1))))
        return fitsTrails ? .routeFits(length) : .routeUncertain(length)
    }
}

private extension RouteProgress {
    var message: LocalizedStringResource {
        switch step {
        case .READING: .routeReading
        case .PLACES: .routePlaces(Int(done) + 1, Int(total))
        case .TRAILS: .routeTrails
        case .MATCHING: .routeMatching
        }
    }
}

private let searchesPerDay = Int(ScannerCore.route.SEARCHES_PER_DAY)

private extension RouteFailure {
    var message: LocalizedStringResource {
        switch self {
        case .LIMIT_REACHED: .routeLimitReached(searchesPerDay)
        case .NO_NAMES: .routeNoNames
        case .NOT_FOUND: .routeNotFound
        case .TOO_LARGE: .routeTooLarge
        case .NO_TRAILS: .routeNoTrails
        case .BUSY: .routeBusy
        case .OFFLINE: .routeOffline
        case .SERVICE_FAILED: .routeServiceFailed
        }
    }
}
