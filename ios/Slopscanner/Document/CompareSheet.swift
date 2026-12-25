import SwiftUI

extension BlockPlace: @retroactive Identifiable {
    public var id: String { description }
}

/// Shows a passage of the text next to its photo to correct it. Closing the sheet keeps the changes. If the passage is in
/// doubt, the user can go from there to the next one.
struct CompareSheet: View {
    @State var place: BlockPlace
    let document: OpenDocument
    @Environment(\.dismiss) private var dismiss
    @State private var comparison: Comparison?
    @State private var texts: [String] = []

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    if let comparison { parts(of: comparison) } else { ProgressView().frame(maxWidth: .infinity) }
                }
                .padding(16)
            }
            .navigationTitle(Text(.compare))
            .navigationBarTitleDisplayMode(.inline)
            .safeAreaBar(edge: .bottom) { if let comparison, !comparison.doubtfulWords.isEmpty { actions(for: comparison) } }
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
        .task(id: place.id, load)
        .onDisappear(perform: save)
    }

    /// Every part of the text with its piece of the photo: above a paragraph, and next to the cells of a table row.
    @ViewBuilder
    private func parts(of comparison: Comparison) -> some View {
        let doubts = comparison.doubtfulWords
        if !doubts.isEmpty {
            Text(.doubtfulWords(doubts.joined(separator: ", "))).frame(maxWidth: .infinity, alignment: .leading)
        }
        ForEach(texts.indices, id: \.self) { index in
            let layout = comparison.block.isRow ? AnyLayout(HStackLayout(spacing: 12)) : AnyLayout(VStackLayout(spacing: 12))
            layout {
                PhotoStrip(comparison: comparison, part: index)
                TextField(text: $texts[index], axis: .vertical) { EmptyView() }
                    .lineLimit(1...10)
                    .padding(12)
                    .background(Color.container, in: .rect(cornerRadius: 12))
                    .overlay { RoundedRectangle(cornerRadius: 12).stroke(Color.outline) }
            }
        }
    }

    private func actions(for comparison: Comparison) -> some View {
        ActionBar {
            Button(.skip) { save(); goOn() }.glassButton(isProminent: false)
            Button(.looksRight) { document.confirm(comparison: comparison, parts: texts); goOn() }.glassButton(isProminent: true)
        }
    }

    @Sendable
    private func load() async {
        guard comparison == nil else { return }
        guard let loaded = try? await document.compare(place: place) else { return dismiss() }
        texts = loaded.texts
        comparison = loaded
    }

    /// Leaves nothing to save behind, because closing the sheet saves again.
    private func goOn() {
        comparison = nil
        if let next = document.state.value.nextDoubtfulPlace(place: place) { place = next } else { dismiss() }
    }

    private func save() {
        if let comparison, texts != comparison.texts { document.edit(comparison: comparison, parts: texts) }
    }
}
