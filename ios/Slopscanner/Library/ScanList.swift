import SwiftUI

/// The scans that were found below the kinds to choose from.
struct ScanList: View {
    let selection: ScanSelection
    @Binding var kind: DocumentKind?
    let isSearch: Bool
    let onOpen: (OpenScan) -> Void

    var body: some View {
        let kinds = selection.availableKinds
        ScrollView {
            if !kinds.isEmpty { KindFilter(kinds: kinds, selected: selection.kind) { kind = $0 } }
            LazyVStack(spacing: 12) {
                ForEach(selection.matches, id: \.scan.id) { match in
                    Button { onOpen(OpenScan(id: match.scan.id, page: match.excerpt.map { Int($0.index) })) } label: { ScanRow(match: match) }
                        .buttonStyle(.plain)
                }
            }
            .padding(16)
        }
        .overlay { if selection.matches.isEmpty { placeholder } }
    }

    @ViewBuilder
    private var placeholder: some View {
        if isSearch {
            Text(.nothingFound).foregroundStyle(Color.muted).multilineTextAlignment(.center).padding(40)
        } else {
            EmptyLibrary()
        }
    }
}

/// Lets the user see only one of the kinds. Another tap on it brings back all scans.
private struct KindFilter: View {
    let kinds: [DocumentKind]
    let selected: DocumentKind?
    let onSelect: (DocumentKind?) -> Void

    var body: some View {
        ChipRow {
            ForEach(kinds, id: \.self) { kind in
                let isSelected = kind == selected
                Button(kind.label) { onSelect(isSelected ? nil : kind) }
                    .glassButton(isProminent: isSelected)
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
            }
        }
    }
}
