import SwiftUI

/// A small page with its number.
struct PageTile<Marks: View>: View {
    private static var a4Ratio: CGFloat { 210 / 297 }

    let photo: FilePath
    let format: PageFormat?
    let number: Int
    let isLarge: Bool
    @ViewBuilder let marks: Marks

    var body: some View {
        VStack(spacing: 6) {
            PhotoFile(path: photo, maxEdge: isLarge ? 1600 : 800) { image in
                PhotoOnSheet(image: image, format: format) { marks }
                    .overlay { Rectangle().stroke(Color.outline, lineWidth: 0.5) }
                    .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
            }
            .frame(maxWidth: .infinity)
            .background { Color.container.aspectRatio(Self.a4Ratio, contentMode: .fit).opacity(0.5) }
            Text(number, format: .number).font(.subheadline.weight(.medium))
        }
        .contentShape(.rect)
        .accessibilityElement(children: .ignore)
    }
}
