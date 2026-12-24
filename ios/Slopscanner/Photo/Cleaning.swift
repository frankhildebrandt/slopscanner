import SwiftUI

/// Lets a line wander down a photo, above which it already looks like the result.
struct Cleaning: View, Animatable {
    let image: UIImage
    let result: UIImage
    var share: Double

    var animatableData: Double {
        get { share }
        set { share = newValue }
    }

    var body: some View {
        Image(uiImage: image)
            .resizable()
            .overlay {
                GeometryReader { space in
                    let y = space.size.height * share
                    Image(uiImage: result).resizable().mask(alignment: .top) { Rectangle().frame(height: y) }
                    Color.highlight.frame(height: 3).offset(y: y).opacity(share < 1 ? 1 : 0)
                }
            }
            .aspectRatio(image.size, contentMode: .fit)
    }
}
