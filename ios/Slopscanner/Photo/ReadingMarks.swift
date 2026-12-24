import SwiftUI

/// Shows how a page is being read and what has been found on it.
struct ReadingMarks: View {
    let state: DocumentState
    let index: Int
    /// Tells pages whose lines have been marked already, because that is only done once.
    @Binding var markedPages: Set<FilePath>

    var body: some View {
        let page = state.pages[index]
        if let position = state.readingPosition(index: Int32(index)) {
            ReadingLine(position: CGFloat(position))
        } else if !page.newLines.isEmpty, !markedPages.contains(page.original) {
            FoundLines(lines: page.newLines) { markedPages.insert(page.original) }
        } else if state.activity.fastPage == index {
            ReadingLight()
        }
    }
}

/// A light that wanders down the photo again and again while its text is being looked for.
private struct ReadingLight: View {
    private static let sweep = 1.1
    private static let height = 0.18

    var body: some View {
        TimelineView(.animation) { timeline in
            let share = timeline.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: Self.sweep) / Self.sweep
            GeometryReader { space in
                LinearGradient(colors: [.clear, .highlight.opacity(0.4)], startPoint: .top, endPoint: .bottom)
                    .frame(height: space.size.height * Self.height)
                    .offset(y: space.size.height * (share * (1 + Self.height) - Self.height))
            }
        }
        .clipped()
        .accessibilityHidden(true)
    }
}

/// Marks the lines of text that have been found one after another. The marks fade away.
private struct FoundLines: View {
    private static let marking = 0.9
    private static let fading = 0.5
    /// How long a line takes to be marked, as a share of the page.
    private static let delay = 0.12

    let lines: [LinePlace]
    let onEnd: () -> Void
    @State private var start = Date.now

    var body: some View {
        TimelineView(.animation) { timeline in
            let time = timeline.date.timeIntervalSince(start)
            Canvas { context, size in
                context.opacity = 0.4 * (1 - (time - Self.marking) / Self.fading).clamped
                for line in lines {
                    let share = ((time / Self.marking * (1 + Self.delay) - Double(line.top)) / Self.delay).clamped
                    context.fill(Path(line.frame(in: size, share: share)), with: .color(.highlight))
                }
            }
        }
        .task {
            try? await Task.sleep(for: .seconds(Self.marking + Self.fading))
            onEnd()
        }
        .accessibilityHidden(true)
    }
}

/// Marks how far a photo has been read, from 0 at the top to 1 at the bottom, and shades the rest of it.
struct ReadingLine: View {
    let position: CGFloat

    var body: some View {
        GeometryReader { space in
            Color.black.opacity(0.35)
                .overlay(alignment: .top) { Color.highlight.frame(height: 2) }
                .overlay(alignment: .topTrailing) {
                    Image(systemName: "bookmark.fill").font(.title2).foregroundStyle(Color.highlight).offset(y: -4)
                }
                .frame(height: space.size.height * (1 - position), alignment: .top)
                .offset(y: space.size.height * position)
        }
        .animation(.smooth(duration: 0.8), value: position)
        .accessibilityHidden(true)
    }
}

private extension LinePlace {
    func frame(in size: CGSize, share: Double) -> CGRect {
        CGRect(
            x: CGFloat(left) * size.width, y: CGFloat(top) * size.height,
            width: CGFloat(width) * share * size.width, height: CGFloat(height) * size.height
        )
    }
}

private extension Double {
    var clamped: Double { min(max(self, 0), 1) }
}
