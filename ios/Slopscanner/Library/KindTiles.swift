import SwiftUI

/// The tags and how many scans have them.
struct KindTiles: View {
    let kinds: [KindCount]
    let onOpen: (DocumentKind) -> Void

    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(spacing: 12), count: 2), spacing: 12) {
            ForEach(kinds, id: \.kind) { kind in
                Button { onOpen(kind.kind) } label: { tile(kind) }.buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 16)
    }

    private func tile(_ kind: KindCount) -> some View {
        HStack(spacing: 12) {
            Image(systemName: kind.kind.icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 28)
            Text(kind.kind.label).lineLimit(1).frame(maxWidth: .infinity, alignment: .leading)
            Text(kind.count, format: .number).foregroundStyle(Color.muted)
        }
        .padding(16)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .contentShape(.rect)
    }
}
