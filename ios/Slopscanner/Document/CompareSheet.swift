import SwiftUI

extension BlockPlace: @retroactive Identifiable {
    public var id: String { description }
}

/// Shows a passage of the text next to its photo to correct it. Closing the sheet keeps the changes.
struct CompareSheet: View {
    let place: BlockPlace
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
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
        .task(load)
        .onDisappear(perform: save)
    }

    /// Every part of the text with its piece of the photo: above a paragraph, and next to the cells of a table row.
    @ViewBuilder
    private func parts(of comparison: Comparison) -> some View {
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

    @Sendable
    private func load() async {
        guard comparison == nil else { return }
        guard let loaded = try? await document.compare(place: place) else { return dismiss() }
        texts = loaded.texts
        comparison = loaded
    }

    private func save() {
        if let comparison, texts != comparison.texts { document.edit(comparison: comparison, parts: texts) }
    }
}
