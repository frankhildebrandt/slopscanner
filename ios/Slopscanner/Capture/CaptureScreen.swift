import SwiftUI

/// What the camera sees, what to do for a better photo, and how much of that the camera does on its own.
struct CaptureScreen: View {
    let onEnd: ([URL]) -> Void
    @State private var model = CaptureModel()
    @State private var isLeaving = false

    var body: some View {
        VStack(spacing: 12) {
            HStack(spacing: 12) {
                Button(.cancel, systemImage: "xmark") { if model.photos.isEmpty { onEnd([]) } else { isLeaving = true } }
                HintLabel(model: model).frame(maxWidth: .infinity)
                LampSwitch(isOn: model.isLampOn, onToggle: model.toggleLamp)
            }
            .labelStyle(.iconOnly)
            .buttonStyle(.glass)
            .buttonBorderShape(.circle)
            .controlSize(.large)
            .padding(.horizontal, 16)
            Spacer()
            ModePicker(mode: $model.mode)
            CaptureBar(model: model) { onEnd(model.photos) }
        }
        .background { Viewfinder(model: model) }
        .task { await model.run() }
        .onAppear { ScreenLock.hold(true) }
        .onDisappear { ScreenLock.hold(false) }
        .alert(.discardPhotosTitle, isPresented: $isLeaving) {
            Button(.discard, role: .destructive) { onEnd([]) }
            Button(.cancel, role: .cancel) {}
        }
    }
}
