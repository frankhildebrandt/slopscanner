import SwiftUI

/// Holds the main actions of a screen within reach of the thumb. They float on glass above the content.
struct ActionBar<Actions: View>: View {
    @ViewBuilder let actions: Actions

    var body: some View {
        GlassEffectContainer(spacing: 12) {
            HStack(spacing: 12) { actions }
        }
        .fontWeight(.medium)
        .lineLimit(1)
        .minimumScaleFactor(0.7)
        .controlSize(.large)
        .buttonSizing(.flexible)
        .padding(.horizontal, 20)
        .padding(.vertical, 8)
    }
}

/// Small glass buttons in a row that can be longer than the screen is wide.
struct ChipRow<Chips: View>: View {
    @ViewBuilder let chips: Chips

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            GlassEffectContainer(spacing: 8) {
                HStack(spacing: 8) { chips }
            }
            .font(.subheadline.weight(.medium))
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
        }
        .scrollClipDisabled()
    }
}

extension View {
    /// Glass in the color of the app for what matters most on the screen, plain glass for the rest.
    @ViewBuilder
    func glassButton(isProminent: Bool) -> some View {
        if isProminent { buttonStyle(.glassProminent).foregroundStyle(Color.onAccent) } else { buttonStyle(.glass) }
    }
}
