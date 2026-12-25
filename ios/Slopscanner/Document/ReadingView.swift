import SwiftUI

/// Shows how the language model works its way down a page, and below it what it has written so far.
struct ReadingView: View {
    let state: DocumentState
    let reading: AccurateReading

    var body: some View {
        VStack(spacing: 0) {
            PhotoFile(path: state.pages[reading.page].photo, maxEdge: 1600) { image in
                PhotoOnSheet(image: image, format: state.style.format) {
                    if let position = state.readingPosition(index: Int32(reading.page)) { ReadingLine(position: CGFloat(position)) }
                }
                .shadow(radius: 1)
            }
            .padding(16)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            Divider()
            GrowingText(text: reading.text)
        }
    }
}

/// Shows the text while it is being written and follows its end.
struct GrowingText: View {
    let text: String

    var body: some View {
        ScrollView { Text(verbatim: text).frame(maxWidth: .infinity, alignment: .leading).padding(16) }
            .defaultScrollAnchor(.top, for: .alignment)
            .defaultScrollAnchor(.bottom, for: .sizeChanges)
    }
}
