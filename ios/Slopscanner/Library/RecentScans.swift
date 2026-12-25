import SwiftUI

/// The first pages of the latest scans, large enough to know them again at a glance.
struct RecentScans: View {
    let scans: [Scan]
    let onOpen: (_ id: String) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(alignment: .top, spacing: 16) {
                ForEach(scans, id: \.id) { scan in
                    Button { onOpen(scan.id) } label: { RecentScan(scan: scan) }.buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 16)
        }
    }
}

private struct RecentScan: View {
    let scan: Scan

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Thumbnail(photo: scan.pages[0].photo, maxEdge: 800, size: CGSize(width: 132, height: 165))
            Text(verbatim: scan.displayTitle).font(.subheadline.weight(.medium)).lineLimit(2).padding(.top, 4)
            Text(scan.createdOn, format: .dateTime.day().month().year()).font(.caption).foregroundStyle(Color.muted)
        }
        .multilineTextAlignment(.leading)
        .frame(width: 132, alignment: .leading)
        .contentShape(.rect)
    }
}
