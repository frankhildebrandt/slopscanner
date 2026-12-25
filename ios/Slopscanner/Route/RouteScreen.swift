import SwiftUI

/// Lets the user tap along the route on a map, look for it on earth and share it. The title names the file.
struct RouteScreen: View {
    let model: RouteModel
    let title: String
    @State private var exporter = DocumentExporter()
    @State private var isSharing = false
    @Environment(\.dismiss) private var dismiss

    private var state: RouteState { model.state }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                status
                PhotoFile(path: model.file) { RoutePhoto(image: $0, state: state, onTap: model.tap) }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .background(Color.background)
            .navigationTitle(Text(.findRoute))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(.back, systemImage: "xmark") { dismiss() } }
                ToolbarItem(placement: .primaryAction) {
                    Button(.undo, systemImage: "arrow.uturn.backward", action: model.route.undo)
                        .disabled(state.taps.isEmpty || state.progress != nil)
                }
            }
            .safeAreaBar(edge: .bottom) {
                VStack(spacing: 0) {
                    ActionBar { action }
                    if state.route != nil { RouteCredit().padding(.horizontal, 20) }
                }
            }
        }
        .exportedFile(from: exporter)
        .alert(.routeDisclaimerTitle, isPresented: $isSharing) {
            Button(.shareGpx) { exporter.share { try await model.write(title: title) } }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.routeDisclaimer)
        }
        .onDisappear { model.route.stop() }
    }

    /// Can be scrolled if large letters leave too little room for it. A warning must never be cut off.
    private var status: some View {
        let status = RouteStatus(state: state).padding(16)
        return ViewThatFits(in: .vertical) {
            status
            ScrollView { status }
        }
    }

    @ViewBuilder
    private var action: some View {
        if state.progress != nil {
            Button(.cancel, action: model.route.stop).buttonStyle(.glass)
        } else if state.route != nil {
            Button(.shareGpx, systemImage: "square.and.arrow.up") { isSharing = true }.glassButton(isProminent: true)
        } else {
            Button(.searchRoute, systemImage: "magnifyingglass", action: model.route.search)
                .glassButton(isProminent: true)
                .disabled(!state.canSearch)
        }
    }
}
