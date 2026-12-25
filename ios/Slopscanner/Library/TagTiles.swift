import SwiftUI

/// The tags and how many scans have them.
struct TagTiles: View {
    let tags: [TagCount]
    let onOpen: (DocumentTag) -> Void

    var body: some View {
        LazyVGrid(columns: Array(repeating: GridItem(spacing: 12), count: 2), spacing: 12) {
            ForEach(tags, id: \.tag) { count in
                Button { onOpen(count.tag) } label: { tile(count) }.buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 16)
    }

    private func tile(_ count: TagCount) -> some View {
        HStack(spacing: 8) {
            Image(systemName: count.tag.icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 28)
            Text(count.tag.label).lineLimit(1).minimumScaleFactor(0.8).frame(maxWidth: .infinity, alignment: .leading)
            Text(count.count, format: .number).foregroundStyle(Color.muted)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 16)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .contentShape(.rect)
    }
}
