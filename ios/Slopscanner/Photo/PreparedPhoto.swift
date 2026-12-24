import SwiftUI

/// Shows a photo and what is being done to it: how a page is cut out, smoothed or cleaned.
struct PreparedPhoto: View {
    let preparation: Preparation
    @State private var share = 0.0

    var body: some View {
        content.onAppear { withAnimation(.easeInOut(duration: 0.7).delay(0.2)) { share = 1 } }
    }

    @ViewBuilder
    private var content: some View {
        let image = preparation.image.image
        if let outline = preparation.outline {
            CutOut(image: image, outline: outline.corners.map { CGPoint(x: $0.x, y: $0.y) }, share: share)
        } else if let grid = preparation.shifts {
            Smoothing(image: image, grid: grid, share: share)
        } else if let result = preparation.result {
            Cleaning(image: image, result: result.image, share: share)
        } else {
            Image(uiImage: image).resizable().scaledToFit()
        }
    }
}
