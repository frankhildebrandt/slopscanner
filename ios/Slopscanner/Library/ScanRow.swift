import SwiftUI

/// A scan with what was found in it.
struct ScanRow: View {
    let match: ScanMatch

    var body: some View {
        HStack(spacing: 16) {
            Thumbnail(photo: match.scan.pages[0].photo)
            VStack(alignment: .leading, spacing: 4) {
                Text(match.scan.title ?? String(localized: .untitled)).fontWeight(.medium).lineLimit(1)
                details.font(.subheadline).foregroundStyle(Color.muted).lineLimit(2)
            }
            Spacer(minLength: 0)
        }
        .padding(12)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .contentShape(.rect)
    }

    private var details: Text {
        if let excerpt = match.excerpt { Text(excerpt.highlighted) } else { Text(match.scan.summary) }
    }
}

/// Shows the top of the page, because a letterhead or a heading tells documents apart best.
private struct Thumbnail: View {
    let photo: FilePath

    var body: some View {
        Color.white
            .overlay(alignment: .top) { PhotoFile(path: photo, maxEdge: 400) { Image(uiImage: $0).resizable().scaledToFill() } }
            .frame(width: 48, height: 60)
            .clipShape(.rect(cornerRadius: 8))
            .overlay { RoundedRectangle(cornerRadius: 8).stroke(Color.outline) }
            .accessibilityHidden(true)
    }
}

private extension Scan {
    var summary: String {
        let date = Date(timeIntervalSince1970: TimeInterval(createdAt.epochSeconds)).formatted(date: .abbreviated, time: .shortened)
        let kindName = kind == .OTHER ? nil : String(localized: kind.label)
        return [date, String(localized: .pageCount(pages.count)), kindName].compactMap(\.self).joined(separator: " · ")
    }
}

private extension Excerpt {
    /// The words that were searched for stand out.
    var highlighted: AttributedString {
        words.enumerated().reduce(into: AttributedString("\(String(localized: .pageNumber(Int(index) + 1))):")) { text, word in
            var part = AttributedString(word.element)
            if hits.contains(Int32(word.offset)) {
                part.foregroundColor = .accent
                part.inlinePresentationIntent = .stronglyEmphasized
            }
            text += AttributedString(" ") + part
        }
    }
}
