import SwiftUI

/// Shows the top of the page, because a letterhead or a heading tells documents apart best.
struct Thumbnail: View {
    let photo: FilePath
    let maxEdge: Int
    let size: CGSize

    var body: some View {
        Color.white
            .overlay(alignment: .top) { PhotoFile(path: photo, maxEdge: maxEdge) { Image(uiImage: $0).resizable().scaledToFill() } }
            .frame(width: size.width, height: size.height)
            .clipShape(.rect(cornerRadius: 8))
            .overlay { RoundedRectangle(cornerRadius: 8).stroke(Color.outline) }
            .accessibilityHidden(true)
    }
}
