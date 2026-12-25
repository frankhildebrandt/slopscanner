import SwiftUI

/// The latest scans, and the ways to all others: by their tag, or by what was found in them.
struct StartView: View {
    let overview: Overview
    let library: LibraryModel

    var body: some View {
        if overview.recent.isEmpty { EmptyLibrary() } else { ScrollView { sections } }
    }

    private var sections: some View {
        VStack(spacing: 24) {
            StartSection(title: .recentScans) {
                RecentScans(scans: overview.recent) { library.open(OpenScan(id: $0)) }
            } action: {
                Button(.showAll) { library.showScans(of: nil) }.font(.subheadline.weight(.medium))
            }
            if !overview.kinds.isEmpty {
                StartSection(title: .tags) { KindTiles(kinds: overview.kinds, onOpen: library.showScans) } action: { EmptyView() }
            }
            if !overview.directory.isEmpty {
                StartSection(title: .directory) { DirectoryCard(sections: overview.directory, onOpen: library.showDirectory) } action: { EmptyView() }
            }
        }
        .padding(.vertical, 16)
    }
}

private struct StartSection<Content: View, Action: View>: View {
    let title: LocalizedStringResource
    @ViewBuilder let content: Content
    @ViewBuilder let action: Action

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                Text(title).font(.title3.weight(.semibold)).accessibilityAddTraits(.isHeader)
                Spacer()
                action
            }
            .padding(.horizontal, 16)
            content
        }
    }
}
