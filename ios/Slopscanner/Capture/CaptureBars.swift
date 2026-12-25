import SwiftUI

/// Shows whether the lamp is on, no matter whether the user or the assistant has turned it on.
struct LampSwitch: View {
    let isOn: Bool
    let onToggle: () -> Void

    var body: some View {
        Button(isOn ? .lampOff : .lampOn, systemImage: isOn ? "bolt.fill" : "bolt.slash", action: onToggle)
    }
}

/// How much the camera does on its own.
struct ModePicker: View {
    @Binding var mode: CaptureMode

    var body: some View {
        Picker(selection: $mode) {
            ForEach(CaptureMode.allCases, id: \.self) { Text($0.label) }
        } label: { EmptyView() }
            .pickerStyle(.segmented)
            .glassEffect()
            .padding(.horizontal, 16)
    }
}

/// The number of photos with a way to take the last one back, the shutter, and the way out.
struct CaptureBar: View {
    let model: CaptureModel
    let onDone: () -> Void

    var body: some View {
        HStack {
            ZStack {
                if !model.photos.isEmpty {
                    Button(action: model.discardLastPhoto) {
                        Label(.photoCount(model.photos.count), systemImage: "arrow.uturn.backward").lineLimit(1)
                    }
                    .buttonStyle(.glass)
                    .disabled(model.isTaking)
                    .accessibilityLabel(Text(.discardPhoto))
                    .accessibilityValue(Text(.photoCount(model.photos.count)))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Shutter(action: model.takePhoto).disabled(model.isTaking)
            ZStack {
                if !model.photos.isEmpty { Button(.done, action: onDone).glassButton(isProminent: true).disabled(model.isTaking) }
            }
            .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .controlSize(.large)
        .padding(16)
    }
}

private struct Shutter: View {
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Circle().padding(9).overlay { Circle().strokeBorder(lineWidth: 4) }.frame(width: 72, height: 72)
                .background(.black.opacity(0.4), in: .circle)
        }
        .buttonStyle(.plain)
        .foregroundStyle(.white)
        .accessibilityLabel(Text(.takePhoto))
    }
}

private extension CaptureMode {
    var label: LocalizedStringResource {
        switch self {
        case .MANUAL: .captureManual
        case .AUTO: .captureAuto
        case .ASSISTED: .captureAssisted
        }
    }
}
