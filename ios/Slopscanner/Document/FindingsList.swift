import ScannerCore
import SwiftUI

/// Everything in the document that is of use on its own: its QR codes, and what can be called, written to, opened or visited.
struct FindingsList: View {
    let state: DocumentState

    var body: some View {
        List {
            Group {
                ForEach(state.codes, id: \.content) { CodeRow(code: $0) }
                ForEach(state.findings, id: \.text) { finding in
                    FindingRow(text: finding.text, link: finding.link, action: finding.kind.action) {
                        Image(systemName: finding.kind.icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 32)
                    }
                }
            }
            .listRowBackground(Color.container)
        }
        .scrollContentBackground(.hidden)
        .overlay {
            if state.isIdle, state.codes.isEmpty, state.findings.isEmpty {
                Text(.noFindings).foregroundStyle(Color.muted).multilineTextAlignment(.center).padding(40)
            }
        }
    }
}

/// A QR code with its picture, which can be shared to be scanned again.
private struct CodeRow: View {
    let code: SavedCode

    var body: some View {
        FindingRow(text: code.content, link: code.link, action: code.link == nil ? .qrCode : .openCode) {
            ShareLink(item: code.picture.url) {
                PhotoFile(path: code.picture, maxEdge: 400) { Image(uiImage: $0).resizable().scaledToFit() }
                    .frame(width: 72, height: 72)
                    .clipShape(.rect(cornerRadius: 8))
            }
            .accessibilityLabel(Text(.shareCode))
        }
    }
}

/// A text to copy. A tap on it does what it is meant for.
private struct FindingRow<Leading: View>: View {
    let text: String
    let link: String?
    let action: LocalizedStringResource
    @ViewBuilder let leading: Leading
    @Environment(\.openURL) private var openURL

    var body: some View {
        HStack(spacing: 16) {
            leading
            if let url = link.flatMap({ URL(string: $0) }) {
                Button { openURL(url) } label: { label }
            } else {
                label
            }
            CopyButton(text: text)
        }
        .buttonStyle(.borderless)
    }

    private var label: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(verbatim: text).foregroundStyle(Color.primary).lineLimit(4)
            Text(action).font(.subheadline).foregroundStyle(link == nil ? Color.muted : Color.accentColor)
        }
        .multilineTextAlignment(.leading)
        .frame(maxWidth: .infinity, alignment: .leading)
        .contentShape(.rect)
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

private extension FindingKind {
    var icon: String {
        switch self {
        case .PHONE: "phone"
        case .EMAIL: "envelope"
        case .WEBSITE: "globe"
        case .ADDRESS: "mappin.and.ellipse"
        case .IBAN: "building.columns"
        }
    }

    /// What a tap does. A bank account can only be copied.
    var action: LocalizedStringResource {
        switch self {
        case .PHONE: .call
        case .EMAIL: .writeEmail
        case .WEBSITE: .openWebsite
        case .ADDRESS: .showOnMap
        case .IBAN: .bankAccount
        }
    }
}
