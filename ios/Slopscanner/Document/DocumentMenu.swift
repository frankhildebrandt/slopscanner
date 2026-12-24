import SwiftUI

/// What can be done to the document as a whole. Its name is also the one of exported files.
struct DocumentMenu: View {
    let model: DocumentModel
    let onDelete: () -> Void
    @State private var name = ""
    @State private var isRenaming = false
    @State private var isRemaking = false
    @State private var isDeleting = false

    var body: some View {
        Menu {
            Button(.rename, systemImage: "pencil") { name = model.state.title ?? ""; isRenaming = true }
            if model.state.canRemakePages {
                Button(.remakePages, systemImage: "sparkles") { isRemaking = true }
            }
            Button(.delete, systemImage: "trash", role: .destructive) { isDeleting = true }
        } label: {
            Label(.more, systemImage: "ellipsis")
        }
        .disabled(!model.state.isIdle)
        .alert(.rename, isPresented: $isRenaming) {
            TextField(text: $name) { Text(.untitled) }
            Button(.save) { model.document.rename(name: name) }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.renameHint)
        }
        .alert(.remakePagesTitle, isPresented: $isRemaking) {
            Button(.remakePages, role: .destructive, action: model.document.remakePages)
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.remakePagesDescription)
        }
        .alert(.deleteTitle, isPresented: $isDeleting) {
            Button(.delete, role: .destructive, action: onDelete)
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.deleteDescription)
        }
    }
}
