import ScannerCore
import SwiftUI

/// One field so that a pair of coordinates can be pasted straight from a map.
struct RouteCoordinates: View {
    let route: OpenRoute
    let editing: Bool
    @State private var text: String
    @FocusState private var isWriting: Bool

    init(route: OpenRoute, coordinates: String?) {
        self.route = route
        editing = coordinates != nil
        _text = State(initialValue: coordinates ?? "")
    }

    var body: some View {
        let point = ScannerCore.route.parseMapCoordinates(text: text)
        NavigationStack {
            Form {
                Section {
                    TextField(text: $text) { Text(.routeCoordinates) }
                        .keyboardType(.numbersAndPunctuation)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)
                        .focused($isWriting)
                        .submitLabel(.done)
                        .onSubmit { if let point { route.addAnchor(point: point) } }
                } footer: {
                    VStack(alignment: .leading, spacing: 8) {
                        Text(.routeCoordinateHint)
                        if !text.isEmpty && point == nil {
                            Text(.routeCoordinateInvalid).foregroundStyle(.red)
                        }
                    }
                }
                if editing {
                    Button(role: .destructive, action: route.removeAnchor) { Label(.delete, systemImage: "trash") }
                }
            }
            .navigationTitle(Text(.routeCoordinates))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(.cancel, action: route.cancelAnchor)
                }
            }
            .safeAreaBar(edge: .bottom) {
                ActionBar {
                    Button(editing ? .save : .routeAddAnchor) { if let point { route.addAnchor(point: point) } }
                        .glassButton(isProminent: true)
                        .disabled(point == nil)
                }
            }
            .onAppear { isWriting = true }
        }
        .presentationDetents([.medium, .large])
    }
}
