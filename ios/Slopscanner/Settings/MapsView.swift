import ScannerCore
import SwiftUI

/// Lets the user download the areas in which routes are found without a network.
struct MapsView: View {
    let maps: OfflineMaps
    @State private var state = [OfflineMap]()

    var body: some View {
        List {
            Section {
                rows(state.filter { !$0.area.isInGermany })
            } header: {
                Text(.offlineMapsNote).textCase(nil).font(.subheadline).padding(.bottom, 8)
            }
            Section(.germany) { rows(state.filter(\.area.isInGermany)) }
        }
        .navigationTitle(Text(.offlineMaps))
        .navigationBarTitleDisplayMode(.inline)
        .task { await follow() }
    }

    private func rows(_ maps: [OfflineMap]) -> some View {
        ForEach(maps, id: \.area) { MapRow(map: $0, maps: self.maps) }
    }

    private func follow() async {
        maps.refresh()
        do {
            for try await state in maps.state.asAsyncSequence() { self.state = state }
        } catch {}
    }
}

/// An area and what can be done with its map.
private struct MapRow: View {
    let map: OfflineMap
    let maps: OfflineMaps

    var body: some View {
        HStack(spacing: 16) {
            VStack(alignment: .leading, spacing: 4) {
                Text(map.area.label)
                Text(status).font(.footnote).foregroundStyle(Color.muted)
                if map.hasFailed { Text(.mapFailed).font(.footnote).foregroundStyle(.red) }
                if let progress = map.progress { ProgressView(value: progress) }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if map.isLoading {
                Button(.cancelDownload, systemImage: "xmark") { maps.cancel(area: map.area) }
            } else {
                Button(map.isSaved ? .mapUpdate : .mapDownload, systemImage: map.isSaved ? "arrow.clockwise" : "arrow.down.circle") {
                    maps.download(area: map.area)
                }
                if map.isSaved { Button(.mapDelete, systemImage: "trash", role: .destructive) { maps.delete(area: map.area) } }
            }
        }
        .labelStyle(.iconOnly)
        .buttonStyle(.borderless)
    }

    /// The date has no time of day, so it is read and shown in GMT.
    private var status: LocalizedStringResource {
        guard let text = map.date, let date = try? Date(text, strategy: .iso8601.year().month().day()) else {
            return .mapSize(Int(map.area.megabytes))
        }
        return .mapDate(date.formatted(Date.FormatStyle(date: .abbreviated, time: .omitted, timeZone: .gmt)))
    }
}
