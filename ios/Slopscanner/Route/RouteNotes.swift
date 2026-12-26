import ScannerCore
import SwiftUI

/// The same names go on the screen and into the GPX file.
let trailLabels = ScannerCore.route.TrailLabels(
    closed: String(localized: .routeClosed),
    restricted: String(localized: .routeRestricted),
    conditional: String(localized: .routeConditional),
    ferrata: String(localized: .routeFerrata),
    hiking: String(localized: .routeHiking),
    mountain: String(localized: .routeMountain),
    demandingMountain: String(localized: .routeDemandingMountain),
    alpine: String(localized: .routeAlpine),
    demandingAlpine: String(localized: .routeDemandingAlpine),
    difficultAlpine: String(localized: .routeDifficultAlpine)
)

/// The numbers and colors match the pins on the photo.
struct RouteNotes: View {
    let route: FoundRoute
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let report = route.report
        NavigationStack {
            List {
                Section {
                    Text(route.dataDate).fontWeight(.semibold)
                    if let grade = route.maximumGrade {
                        Text(grade)
                    } else {
                        Text(.routeGradeUnknown)
                    }
                    if !report.hasWarnings && route.checkedOn != nil { Text(.routeNoWarnings) }
                } footer: {
                    Text(.routeDataNote)
                }
                ForEach(report.sections, id: \.number) { section in
                    HStack(alignment: .top, spacing: 12) {
                        Text(verbatim: String(section.number))
                            .font(.subheadline.bold()).monospacedDigit().foregroundStyle(.white)
                            .padding(6).frame(minWidth: 30, minHeight: 30)
                            .background(RoutePhoto.warningColor(section.info), in: .capsule)
                        VStack(alignment: .leading, spacing: 6) {
                            Text(verbatim: trailLabels.describe(info: section.info)).font(.headline)
                            Text(verbatim: distance(section.fromMeters) + (section.isPoint ? "" : " – " + distance(section.toMeters)))
                                .font(.subheadline).monospacedDigit()
                            if let rule = section.info.condition, !rule.isEmpty {
                                Text(verbatim: String(localized: .routeOsmRule(rule)))
                                    .font(.footnote).foregroundStyle(Color.muted)
                            }
                        }
                    }
                    .accessibilityElement(children: .combine)
                }
                RouteCredit()
            }
            .navigationTitle(Text(.routeTrailNotes))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }

    private func distance(_ meters: Double) -> String {
        Measurement(value: meters.rounded(), unit: UnitLength.meters)
            .formatted(.measurement(width: .abbreviated, usage: .asProvided))
    }
}

extension FoundRoute {
    /// The date has no time of day. Reading and displaying it in GMT keeps the day the same in every time zone.
    var dataDate: LocalizedStringResource {
        guard let checkedOn, let date = try? Date(checkedOn, strategy: .iso8601.year().month().day()) else { return .routeNoData }
        return .routeDataDate(date.formatted(Date.FormatStyle(date: .abbreviated, time: .omitted, timeZone: .gmt)))
    }

    var accessWarning: String? {
        guard let access = report.access else { return nil }
        let label: LocalizedStringResource = switch access {
        case .CLOSED: .routeClosed
        case .RESTRICTED: .routeRestricted
        case .CONDITIONAL: .routeConditional
        }
        return String(localized: label) + " · " + String(localized: .routeAccessWarning)
    }

    var maximumGrade: LocalizedStringResource? {
        guard let difficulty = report.highestDifficulty else { return nil }
        return .routeMaxGrade(trailLabels.grade(difficulty: difficulty))
    }

    var shareWarning: String {
        var warnings = [String]()
        if let accessWarning { warnings.append(accessWarning) }
        if report.hasViaFerrata { warnings.append(String(localized: .routeFerrata)) }
        if let maximumGrade { warnings.append(String(localized: maximumGrade)) }
        if checkedOn == nil { warnings.append(String(localized: .routeNoData)) }
        warnings.append(String(localized: .routeDisclaimer))
        return warnings.joined(separator: "\n\n")
    }
}

func routeLength(_ meters: Double) -> String {
    Measurement(value: meters / 1000, unit: UnitLength.kilometers)
        .formatted(.measurement(width: .abbreviated, usage: .asProvided, numberFormatStyle: .number.precision(.fractionLength(1))))
}
