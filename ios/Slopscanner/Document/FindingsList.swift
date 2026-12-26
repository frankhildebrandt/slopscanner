import SwiftUI

/// Everything in the document that is of use on its own: its QR codes, and what can be typed in, called, written to, opened
/// or visited. If it is the key card of a hotel, the stay comes first.
struct FindingsList: View {
    let model: DocumentModel

    private var state: DocumentState { model.state }

    var body: some View {
        List {
            Group {
                if let stay = state.stay { StayCard(stay: stay, reminder: model.reminder) }
                ForEach(state.codes, id: \.content) { CodeRow(code: $0) }
                ForEach(state.findings, id: \.text) { FindingRow(finding: $0) }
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
        FindingRow(finding: Finding(kind: .CODE, text: code.content, link: code.link)) {
            ShareLink(item: code.picture.url) {
                PhotoFile(path: code.picture, maxEdge: 400) { Image(uiImage: $0).resizable().scaledToFit() }
                    .frame(width: 72, height: 72)
                    .clipShape(.rect(cornerRadius: 8))
            }
            .accessibilityLabel(Text(.shareCode))
        }
    }
}
