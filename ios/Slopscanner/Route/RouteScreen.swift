import SwiftUI

/// Lets the user tap along the route on a map, look for it on earth and share it. The title names the file.
struct RouteScreen: View {
    let model: RouteModel
    let title: String
    @State private var exporter = DocumentExporter()
    @State private var isSharing = false
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var typeSize
    @ScaledMetric(relativeTo: .subheadline) private var lineHeight: CGFloat = 18

    private var state: RouteState { model.state }
    private var isCalibrating: Bool { state.calibration != nil }

    /// Leave room for all three editable points from the first tap, so the map never moves between them.
    private var statusHeight: CGFloat {
        if isCalibrating { return 13 * lineHeight }
        if let route = state.route, route.report.hasWarnings || route.checkedOn == nil { return 16 * lineHeight }
        return 11 * lineHeight
    }

    var body: some View {
        NavigationStack {
            GeometryReader { area in
                VStack(spacing: 0) {
                    // Keep the photo still between taps, even when a hint changes or the text is enlarged.
                    ScrollView {
                        RouteStatus(model: model, showCredit: typeSize.isAccessibilitySize)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 12)
                    }
                    .scrollBounceBehavior(.basedOnSize)
                    .scrollIndicatorsFlash(onAppear: true)
                    .id(state.calibration?.anchors.count)
                    .id(state.canCalibrate)
                    .id(state.route != nil)
                    .frame(height: min(statusHeight, area.size.height * 0.48))
                    PhotoFile(path: model.file) { RoutePhoto(image: $0, state: state, onTap: model.tap) }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .background(Color.background)
            .navigationTitle(Text(isCalibrating ? .routeCalibrate : .findRoute))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    if isCalibrating {
                        Button(.cancel, systemImage: "xmark", action: model.route.cancelCalibration)
                    } else {
                        Button(.back, systemImage: "xmark") { dismiss() }
                    }
                }
                ToolbarItem(placement: .primaryAction) {
                    Button(.undo, systemImage: "arrow.uturn.backward", action: model.route.undo)
                        .disabled(!state.canUndo)
                }
            }
            .safeAreaBar(edge: .bottom) {
                VStack(spacing: 0) {
                    ActionBar { action }
                    if state.route != nil && !typeSize.isAccessibilitySize { RouteCredit().padding(.horizontal, 20) }
                }
            }
        }
        .interactiveDismissDisabled(isCalibrating)
        .sheet(isPresented: Binding { state.calibration?.pending != nil } set: { if !$0 { model.route.cancelAnchor() } }) {
            RouteCoordinates(route: model.route, coordinates: state.calibration?.editing?.coordinates)
        }
        .exportedFile(from: exporter)
        .alert(.routeDisclaimerTitle, isPresented: $isSharing) {
            Button(.shareGpx) { exporter.share { try await model.write(title: title) } }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(verbatim: state.route?.shareWarning ?? String(localized: .routeDisclaimer))
        }
        .onDisappear { model.route.stop() }
    }

    @ViewBuilder
    private var action: some View {
        if let calibration = state.calibration {
            if !state.anchors.isEmpty {
                Button(.routeAutomatic, action: model.route.clearCalibration).buttonStyle(.glass)
            }
            Button(.routeApply, action: model.route.applyCalibration)
                .glassButton(isProminent: true)
                .disabled(!calibration.canApply)
        } else if state.progress != nil {
            Button(.cancel, action: model.route.stop).buttonStyle(.glass)
        } else if state.route != nil {
            Button(.routeEdit, action: model.route.undo).buttonStyle(.glass).disabled(!state.canUndo)
            Button(.shareGpx, systemImage: "square.and.arrow.up") { isSharing = true }.glassButton(isProminent: true)
        } else if state.canRetryTracing {
            Button(.retry, systemImage: "arrow.clockwise", action: model.route.retryTracing).glassButton(isProminent: true)
        } else {
            Button(state.usesMaps ? .searchRouteMaps : .searchRoute, systemImage: "magnifyingglass", action: model.route.search)
                .glassButton(isProminent: true)
                .disabled(!state.canSearch)
        }
    }
}
