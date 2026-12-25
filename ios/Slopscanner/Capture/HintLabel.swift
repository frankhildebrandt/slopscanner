import SwiftUI

/// What to do for a better photo, or what went wrong. It is read out by VoiceOver whenever it changes.
struct HintLabel: View {
    let model: CaptureModel

    var body: some View {
        if let message = model.hasFailed ? .cameraFailed : model.hint?.message { Bubble(message: message) }
    }
}

private struct Bubble: View {
    let message: LocalizedStringResource

    var body: some View {
        Text(message)
            .font(.headline)
            .multilineTextAlignment(.center)
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .glassEffect(in: .rect(cornerRadius: 24))
            .onChange(of: message.key, initial: true) { AccessibilityNotification.Announcement(String(localized: message)).post() }
    }
}

private extension CaptureHint {
    var message: LocalizedStringResource {
        switch self {
        case .FIND_PAGE: .hintFindPage
        case .MORE_LIGHT: .hintMoreLight
        case .CLOSER: .hintCloser
        case .FARTHER: .hintFarther
        case .TURN: .hintTurn
        case .FROM_ABOVE: .hintFromAbove
        case .REFLECTION: .hintReflection
        case .HOLD_STILL: .hintHoldStill
        case .NEXT_PAGE: .hintNextPage
        }
    }
}
