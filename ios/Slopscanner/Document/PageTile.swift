import SwiftUI

/// A small page with its number and with what is being read on it.
struct PageTile: View {
    static let a4Ratio: CGFloat = 210 / 297

    @Bindable var model: DocumentModel
    let index: Int
    let page: DocumentPage
    var isLarge = false

    var body: some View {
        VStack(spacing: 6) {
            PhotoFile(path: page.photo, maxEdge: isLarge ? 1600 : 800) { image in
                PhotoOnSheet(image: image, format: model.state.style.format) {
                    ReadingMarks(state: model.state, index: index, markedPages: $model.markedPages)
                }
                .overlay { Rectangle().stroke(Color.outline, lineWidth: 0.5) }
                .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
            }
            .frame(maxWidth: .infinity)
            .background { Color.container.aspectRatio(Self.a4Ratio, contentMode: .fit).opacity(0.5) }
            Text(index + 1, format: .number).font(.subheadline.weight(.medium))
        }
        .contentShape(.rect)
        .accessibilityElement(children: .ignore)
    }
}
