import ScannerCore
import SwiftUI

/// Lets the user ask the language model anything about the text, and shows its last answer.
struct DocumentQuestion: View {
    let model: DocumentModel
    @State private var question = ""
    @State private var text = HtmlPage()
    @FocusState private var isWriting: Bool

    private var state: DocumentState { model.state }
    private var hasText: Bool { !state.markdown.allSatisfy(\.isWhitespace) }
    private var canAsk: Bool { state.isIdle && !question.allSatisfy(\.isWhitespace) }

    var body: some View {
        VStack(spacing: 0) { content }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
    }

    @ViewBuilder
    private var content: some View {
        if !hasText {
            if state.isIdle { Text(.noText).foregroundStyle(Color.muted).padding(24) }
        } else if model.installer.state != .ready {
            ModelDownload(installer: model.installer).padding(24)
        } else {
            field
            if let growing = state.activity.growingAnswer {
                GrowingText(text: growing)
            } else if let answer = state.answer {
                // Repeats the question, because the user may already be writing the next one.
                Text(verbatim: answer.question)
                    .font(.headline)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 16)
                HtmlView(html: ScannerCore.document.renderText(markdown: answer.markdown), page: text)
            }
        }
    }

    private var field: some View {
        VStack(alignment: .trailing, spacing: 12) {
            TextField(text: $question, axis: .vertical) { Text(.ownQuestion) }
                .lineLimit(1...4)
                .focused($isWriting)
                .disabled(!state.isIdle)
                .onChange(of: question) { question = String(question.prefix(OpenDocument.maxQuestionLength)) }
            Button(.ask, action: ask).glassButton(isProminent: true).disabled(!canAsk)
        }
        .padding(16)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .padding(16)
    }

    private func ask() {
        isWriting = false
        model.ask(question.trimmingCharacters(in: .whitespacesAndNewlines))
    }
}
