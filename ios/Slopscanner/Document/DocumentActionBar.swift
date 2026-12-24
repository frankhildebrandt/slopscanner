import SwiftUI

/// Shows the actions, or the one to stop the language model while it is reading. A notice appears right above them.
struct DocumentActionBar<Actions: View>: View {
    let model: DocumentModel
    @ViewBuilder let actions: Actions

    var body: some View {
        VStack(spacing: 0) {
            DocumentNotice(model: model)
            ActionBar {
                if model.state.activity.accurateReading != nil {
                    Button(.cancel) { model.document.cancelReading() }.buttonStyle(.glass)
                } else {
                    actions.disabled(!model.state.isIdle)
                }
            }
        }
    }
}

/// The latest notice about the document, if there is one.
struct DocumentNotice: View {
    let model: DocumentModel

    var body: some View {
        VStack(spacing: 0) {
            if let notice = model.state.notice {
                NoticeBar(notice: notice, onUndo: model.document.undo, onShown: model.document.noticeShown).id(notice)
            }
        }
        .animation(.default, value: model.state.notice)
    }
}

/// Tells what is being done with which page.
struct ActivityBar: View {
    let state: DocumentState

    var body: some View {
        if !state.pages.isEmpty, let message = state.activity.message(pageCount: state.pages.count) {
            HStack(spacing: 12) {
                ProgressView()
                Text(message).font(.subheadline.weight(.medium))
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
        }
    }
}
