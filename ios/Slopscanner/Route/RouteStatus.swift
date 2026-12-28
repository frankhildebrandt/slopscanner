import ScannerCore
import SwiftUI

/// Tells what to do next, what is being done or what was found.
struct RouteStatus: View {
    let model: RouteModel
    let showCredit: Bool
    private var state: RouteState { model.state }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let draft = state.calibration {
                let count = draft.anchors.count
                Text(.routeAnchorCount(count)).font(.headline)
                if let issue = draft.issue, let message = issue.message {
                    Text(message).fontWeight(.semibold).foregroundStyle(.red)
                } else if count == 2 {
                    Text(.routeAnchorThird)
                } else if count == 3 {
                    Text(.routeAnchorReady)
                }
                if count < 2 { Text(.routeAnchorHint) }
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array(draft.anchors.enumerated()), id: \.offset) { index, anchor in
                        Button { model.route.editAnchor(index: Int32(index)) } label: {
                            HStack {
                                Text(verbatim: "\(index + 1) · \(anchor.coordinates)").monospacedDigit()
                                Image(systemName: "pencil").accessibilityLabel(Text(.edit))
                            }
                            .frame(minHeight: 44)
                            .contentShape(Rectangle())
                        }
                    }
                }
            } else {
                if let failure = state.failure { Text(failure.message).fontWeight(.semibold).foregroundStyle(.red) }
                if let progress = state.progress {
                    working(progress.message)
                } else if let route = state.route {
                    RouteResult(route: route)
                    if showCredit { RouteCredit() }
                } else if state.isTracing {
                    working(.routeTracing)
                } else if state.needsTaps {
                    Text(.routeHint)
                } else if !state.line.isEmpty {
                    if let meters = state.calibratedMeters {
                        Text(.routeCalibrated(routeLength(meters))).fontWeight(.semibold)
                    }
                    if state.canCalibrate {
                        ViewThatFits(in: .horizontal) {
                            HStack { alignmentButtons }
                            VStack(alignment: .leading) { alignmentButtons }
                        }
                    }
                    Text(.routeCheckLine)
                    Text(state.searchNote)
                        .font(.footnote).foregroundStyle(Color.muted)
                }
            }
        }
        .font(.subheadline)
        .frame(maxWidth: .infinity, alignment: .topLeading)
    }

    @ViewBuilder
    private var alignmentButtons: some View {
        Button(.routeCalibrate, systemImage: "mappin.and.ellipse", action: model.route.beginCalibration)
            .buttonStyle(.bordered)
        if !state.anchors.isEmpty {
            Button(.routeAutomatic, action: model.route.clearCalibration).buttonStyle(.borderless)
        }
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
    @State private var showsNotes = false
    @Environment(\.dynamicTypeSize) private var typeSize
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let report = route.report
        let warningColor: Color = colorScheme == .dark ? .red : RoutePhoto.restrictionColor
        let layout = typeSize.isAccessibilitySize ? AnyLayout(VStackLayout(alignment: .leading)) : AnyLayout(HStackLayout())
        layout {
            Text(verbatim: report.hasRestrictions ? route.result : String(localized: route.matchSummary))
                .font(.headline).foregroundStyle(route.fitsTrails ? Color.primary : warningColor)
            if !typeSize.isAccessibilitySize { Spacer(minLength: 0) }
            Button(.routeTrailNotes) { showsNotes = true }
                .buttonStyle(.bordered)
                .sheet(isPresented: $showsNotes) { RouteNotes(route: route) }
        }
        if let warning = route.accessWarning {
            Label(warning, systemImage: "exclamationmark.triangle.fill").fontWeight(.semibold).foregroundStyle(warningColor)
        }
        if report.hasViaFerrata { Text(.routeFerrata).fontWeight(.semibold).foregroundStyle(warningColor) }
        if let grade = route.maximumGrade { Text(grade).fontWeight(.medium) }
        if route.checkedOn == nil { Text(.routeNoData) }
        if !route.gaps.isEmpty { Text(.routeGaps(route.gaps.count)).foregroundStyle(RoutePhoto.gapColor) }
        if !route.geometryMatches { Text(.routeUncertainNote).font(.footnote) }
        Text(.routeCheckResult).font(.footnote)
    }
}

extension FoundRoute {
    /// Put a warning first so it survives truncation in the one-line overview of the document.
    var result: String {
        if report.access == .CLOSED { return String(localized: .routeClosedShort) + " · " + routeLength(meters) }
        if report.hasRestrictions { return String(localized: .routeAccessShort) + " · " + routeLength(meters) }
        if report.hasViaFerrata { return String(localized: .routeFerrata) + " · " + routeLength(meters) }
        if let difficulty = report.highestDifficulty, difficulty != .HIKING {
            return difficulty.code + " · " + routeLength(meters)
        }
        return String(localized: matchSummary)
    }

    fileprivate var matchSummary: LocalizedStringResource {
        let length = routeLength(meters)
        return fitsTrails ? .routeFits(length) : .routeUncertain(length)
    }
}

private extension ScannerCore.route.CalibrationIssue {
    var message: LocalizedStringResource? {
        switch self {
        case .TOO_FEW: nil
        case .TOO_CLOSE: .routeAnchorClose
        case .SCALE: .routeAnchorScale
        case .INCONSISTENT: .routeAnchorInconsistent
        }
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

private extension RouteState {
    /// What the search sends.
    var searchNote: LocalizedStringResource {
        if usesMaps { return .routeMapsFirst }
        return anchors.isEmpty ? .routeSends(searchesPerDay) : .routeManualSends(searchesPerDay)
    }
}

private let searchesPerDay = Int(ScannerCore.route.SEARCHES_PER_DAY)

private extension RouteFailure {
    var message: LocalizedStringResource {
        switch self {
        case .LIMIT_REACHED: .routeLimitReached(searchesPerDay)
        case .READ_FAILED: .routeReadFailed
        case .NO_NAMES: .routeNoNames
        case .NOT_FOUND: .routeNotFound
        case .NOT_IN_MAPS: .routeNotInMaps
        case .TOO_LARGE: .routeTooLarge
        case .NO_TRAILS: .routeNoTrails
        case .BUSY: .routeBusy
        case .OFFLINE: .routeOffline
        case .SERVICE_FAILED: .routeServiceFailed
        case .NOT_SAVED: .routeNotSaved
        }
    }
}
