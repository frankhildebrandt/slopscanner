import SwiftUI

/// The scans that were found below the tags to choose from.
struct ScanList: View {
    let selection: ScanSelection
    @Binding var tag: DocumentTag?
    let isSearch: Bool
    let onOpen: (OpenScan) -> Void

    var body: some View {
        let tags = selection.availableTags
        ScrollView {
            if !tags.isEmpty { TagFilter(tags: tags, selected: selection.tag) { tag = $0 } }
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

/// Lets the user see only the scans with one of the tags. Another tap on it brings back all scans.
private struct TagFilter: View {
    let tags: [DocumentTag]
    let selected: DocumentTag?
    let onSelect: (DocumentTag?) -> Void

    var body: some View {
        ChipRow {
            ForEach(tags, id: \.self) { tag in
                let isSelected = tag == selected
                Button(tag.label) { onSelect(isSelected ? nil : tag) }
                    .glassButton(isProminent: isSelected)
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
            }
        }
    }
}
