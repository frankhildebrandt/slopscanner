import ScannerCore
import SwiftUI

/// What the document is about. The language model starts to write as soon as the user comes here for the first time.
/// If that fails or is stopped, it only tries again when asked to.
struct DocumentSummary: View {
    let model: DocumentModel
    @State private var hasStarted = false
    @State private var text = HtmlPage()

    private var state: DocumentState { model.state }
    private var hasText: Bool { !state.markdown.allSatisfy(\.isWhitespace) }
    private var canStart: Bool { state.isIdle && state.summary == nil && hasText && model.installer.state == .ready }

    var body: some View {
        ZStack(alignment: .top) { content }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .task(id: canStart) {
                guard canStart, !hasStarted else { return }
                hasStarted = true
                model.document.summarize()
            }
    }

    @ViewBuilder
    private var content: some View {
        if let growing = state.activity.growingSummary {
            GrowingText(text: growing)
        } else if let summary = state.summary {
            VStack(spacing: 0) {
                if state.isIdle, state.isSummaryOutdated { outdatedNote }
                HtmlView(html: ScannerCore.document.renderText(markdown: summary.markdown, hint: String(localized: .summaryHint)), page: text)
            }
        } else if state.isIdle {
            if !hasText {
                Text(.nothingToSummarize).foregroundStyle(Color.muted).padding(24)
            } else if model.installer.state != .ready {
                ModelDownload(installer: model.installer, reason: .modelMissingSummary).padding(24)
            } else if hasStarted {
                Button(.summarize, action: model.document.summarize).glassButton(isProminent: true).padding(24)
            }
        }
    }

    /// Offers a new summary, because the text is not the same any more.
    private var outdatedNote: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(.summaryOutdated).font(.subheadline)
            Button(.summarizeAgain, action: model.document.summarize)
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .padding(16)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .padding(16)
    }
}
