import SwiftUI

/// Lets the user correct the kind and the paper size that were recognized and choose the colors.
struct ChoiceBar: View {
    let state: DocumentState
    let document: OpenDocument

    var body: some View {
        ChipRow {
            ChoiceChip(current: state.kind, choices: DocumentKind.allCases, icon: "tag", label: \.label) { document.changeKind(kind: $0) }
            ChoiceChip(current: state.style.format, choices: [nil] + PageFormat.allCases, label: { $0?.label ?? .formatFree }) {
                document.changeStyle(style: PageStyle(format: $0, look: state.style.look))
            }
            ChoiceChip(current: state.style.look, choices: PageLook.allCases, label: \.label) {
                document.changeStyle(style: PageStyle(format: state.style.format, look: $0))
            }
        }
    }
}

/// A chip that shows the current choice and opens a menu with all others.
private struct ChoiceChip<Choice: Hashable>: View {
    let current: Choice
    let choices: [Choice]
    var icon: String?
    let label: (Choice) -> LocalizedStringResource
    let onChoice: (Choice) -> Void

    var body: some View {
        Menu {
            Picker(selection: Binding { current } set: { onChoice($0) }) {
                ForEach(choices, id: \.self) { Text(label($0)) }
            } label: { EmptyView() }
        } label: {
            HStack(spacing: 6) {
                if let icon { Image(systemName: icon) }
                Text(label(current))
                Image(systemName: "chevron.down").font(.caption2)
            }
        }
        .buttonStyle(.glass)
    }
}
