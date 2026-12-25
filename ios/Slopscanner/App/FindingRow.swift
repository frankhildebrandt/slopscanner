import SwiftUI

/// A finding to copy. A tap on it does what it is meant for.
struct FindingRow<Leading: View>: View {
    let finding: Finding
    @ViewBuilder let leading: Leading
    @Environment(\.openURL) private var openURL

    var body: some View {
        HStack(spacing: 16) {
            leading
            if let url = finding.link.flatMap({ URL(string: $0) }) {
                Button { openURL(url) } label: { label }
            } else {
                label
            }
            CopyButton(text: finding.text)
        }
        .buttonStyle(.borderless)
    }

    private var label: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(verbatim: finding.text).foregroundStyle(Color.primary).lineLimit(4)
            Text(finding.action).font(.subheadline).foregroundStyle(finding.link == nil ? Color.muted : Color.accentColor)
        }
        .multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .contentShape(.rect)
    }
}

extension FindingRow where Leading == FindingIcon {
    init(finding: Finding) {
        self.init(finding: finding) { FindingIcon(kind: finding.kind) }
    }
}

struct FindingIcon: View {
    let kind: FindingKind

    var body: some View {
        Image(systemName: kind.icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 32)
    }
}

/// Copies a text and shows for a moment that it has.
private struct CopyButton: View {
    let text: String
    @State private var hasCopied = false

    var body: some View {
        Button(.copy, systemImage: hasCopied ? "checkmark" : "doc.on.doc") {
            UIPasteboard.general.string = text
            hasCopied = true
        }
        .labelStyle(.iconOnly)
        .contentTransition(.symbolEffect(.replace))
        .sensoryFeedback(.success, trigger: hasCopied) { _, isNew in isNew }
        .task(id: hasCopied) {
            if hasCopied, (try? await Task.sleep(for: .seconds(2))) != nil { hasCopied = false }
        }
    }
}
