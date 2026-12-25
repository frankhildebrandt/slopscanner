import SwiftUI

/// Leads to the phone numbers, addresses and all else that was found in the scans, and says how much there is.
struct DirectoryCard: View {
    let sections: [DirectorySection]
    let onOpen: (FindingKind) -> Void

    var body: some View {
        VStack(spacing: 0) {
            ForEach(sections, id: \.kind) { section in
                if section.kind != sections[0].kind { Divider().padding(.horizontal, 16) }
                SectionRow(title: section.kind.label, icon: section.kind.icon) { onOpen(section.kind) } description: {
                    EmptyView()
                } count: {
                    Text(section.entries.count, format: .number).foregroundStyle(Color.muted)
                }
            }
        }
        .background(Color.container, in: .rect(cornerRadius: 24))
        .padding(.horizontal, 16)
    }
}

/// What was found in the scans, each with the ways back to where it comes from.
struct DirectoryList: View {
    let entries: [DirectoryEntry]
    let onOpen: (_ id: String) -> Void

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                ForEach(entries, id: \.finding.text) { entry in
                    VStack(spacing: 4) {
                        FindingRow(finding: entry.finding).padding([.horizontal, .top], 16)
                        ScanChips(scans: entry.scans, onOpen: onOpen)
                    }
                    .background(Color.container, in: .rect(cornerRadius: 24))
                    .clipShape(.rect(cornerRadius: 24))
                }
            }
            .padding(16)
        }
    }
}

private struct ScanChips: View {
    let scans: [Scan]
    let onOpen: (_ id: String) -> Void

    var body: some View {
        ChipRow {
            ForEach(scans, id: \.id) { scan in
                Button { onOpen(scan.id) } label: {
                    Label { Text(verbatim: scan.displayTitle).lineLimit(1).frame(maxWidth: 240) } icon: { Image(systemName: "text.document") }
                }
                .buttonStyle(.glass)
            }
        }
    }
}
