import SwiftUI

/// A scan with what was found in it.
struct ScanRow: View {
    let match: ScanMatch

    var body: some View {
        HStack(spacing: 16) {
            Thumbnail(photo: match.scan.pages[0].photo, maxEdge: 400, size: CGSize(width: 48, height: 60))
            VStack(alignment: .leading, spacing: 4) {
                Text(verbatim: match.scan.displayTitle).fontWeight(.medium).lineLimit(1)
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

private extension Scan {
    var summary: String {
        let date = createdOn.formatted(date: .abbreviated, time: .shortened)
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
