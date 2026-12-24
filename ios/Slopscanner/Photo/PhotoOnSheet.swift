import ScannerCore
import SwiftUI

/// Shows the photo on paper of the given format, just like it will be exported. The marks are drawn on the photo.
struct PhotoOnSheet<Marks: View>: View {
    let image: UIImage
    let format: PageFormat?
    @ViewBuilder let marks: Marks

    var body: some View {
        let sheet = Sheet.Companion.shared.of(
            format: format, photoWidth: Int32(image.size.width * image.scale), photoHeight: Int32(image.size.height * image.scale)
        )
        Color.white
            .aspectRatio(sheet.width / sheet.height, contentMode: .fit)
            .overlay {
                GeometryReader { space in
                    let scale = space.size.width / sheet.width
                    Image(uiImage: image)
                        .resizable()
                        .overlay { marks }
                        .frame(width: sheet.photoWidth * scale, height: sheet.photoHeight * scale)
                        .offset(x: sheet.left * scale, y: sheet.top * scale)
                }
            }
            .accessibilityLabel(Text(.tabPhoto))
    }
}

extension PhotoOnSheet where Marks == EmptyView {
    init(image: UIImage, format: PageFormat?) {
        self.init(image: image, format: format) { EmptyView() }
    }
}
