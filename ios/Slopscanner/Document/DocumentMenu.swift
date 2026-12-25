import SwiftUI

/// What can be done to the document as a whole. Its name is also the one of exported files.
struct DocumentMenu: View {
    let model: DocumentModel
    let onDelete: () -> Void
    @State private var name = ""
    @State private var isRenaming = false
    @State private var isRemaking = false
    @State private var isFollowingLines = false
    @State private var isDeleting = false
    @State private var isTagging = false

    /// Turned on, every line of text and every printed line is straightened. Turned off, the pages are just made once more.
    private var followsLines: Bool { model.state.followsLines }

    var body: some View {
        Menu {
            Button(.rename, systemImage: "pencil") { name = model.state.title ?? ""; isRenaming = true }
            choices
            if model.state.canRemakePages {
                Button(.remakePages, systemImage: "sparkles") { isRemaking = true }
                Toggle(.straightenLines, systemImage: "text.justify", isOn: Binding { followsLines } set: { _ in isFollowingLines = true })
            }
            Button(.delete, systemImage: "trash", role: .destructive) { isDeleting = true }
        } label: {
            Label(.more, systemImage: "ellipsis")
        }
        .disabled(!model.state.isIdle)
        .sheet(isPresented: $isTagging) { TagSheet(model: model) }
        .alert(.rename, isPresented: $isRenaming) {
            TextField(text: $name) { Text(.untitled) }
            Button(.save) { model.document.rename(name: name) }
            Button(.cancel, role: .cancel) {}
        }
        .alert(.remakePagesTitle, isPresented: $isRemaking) {
            Button(.remakePages, role: .destructive, action: model.document.remakePages)
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.correctionsLost)
        }
        .alert(followsLines ? .straightenLinesOffTitle : .straightenLinesTitle, isPresented: $isFollowingLines) {
            Button(followsLines ? .remakePages : .straightenLines, role: .destructive) {
                model.document.followLines(isOn: !followsLines)
            }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.correctionsLost)
        }
        .alert(.deleteTitle, isPresented: $isDeleting) {
            Button(.delete, role: .destructive, action: onDelete)
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.deleteDescription)
        }
    }

    /// Lets the user correct the tags and the paper size that were recognized, or choose the colors.
    @ViewBuilder
    private var choices: some View {
        let state = model.state
        let style = state.style
        Button { isTagging = true } label: {
            Label(.tags, systemImage: "tag")
            Text(verbatim: state.tagList.label ?? String(localized: .noTag))
        }
        choice(.choiceFormat, "doc", current: style.format, of: [nil] + PageFormat.allCases, label: { $0?.label ?? .formatFree }) {
            model.document.changeStyle(style: PageStyle(format: $0, look: style.look))
        }
        choice(.choiceLook, "circle.lefthalf.filled", current: style.look, of: PageLook.allCases, label: \.label) {
            model.document.changeStyle(style: PageStyle(format: style.format, look: $0))
        }
    }

    private func choice<Choice: Hashable>(
        _ title: LocalizedStringResource, _ icon: String, current: Choice, of choices: [Choice],
        label: @escaping (Choice) -> LocalizedStringResource, onChoice: @escaping (Choice) -> Void
    ) -> some View {
        Picker(selection: Binding { current } set: { onChoice($0) }) {
            ForEach(choices, id: \.self) { Text(label($0)) }
        } label: {
            Label(title, systemImage: icon)
        }
        .pickerStyle(.menu)
    }
}
