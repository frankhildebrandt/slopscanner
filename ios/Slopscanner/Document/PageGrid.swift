import SwiftUI

/// Shows all pages at once to put them in another order.
struct ArrangeSheet: View {
    let model: DocumentModel
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ZStack {
                if let progress = model.state.activity.importProgress { ImportView(progress: progress) } else { PageGrid(model: model) }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Color.background)
            .navigationTitle(Text(.arrange))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
    }
}

/// All pages in their order. They can be opened, dragged to another place and added to.
struct PageGrid: View {
    let model: DocumentModel
    @State private var draggedPage: FilePath?
    @State private var source: PageSource?

    private var state: DocumentState { model.state }

    var body: some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 144), spacing: 16)], spacing: 16) {
                ForEach(Array(state.pages.enumerated()), id: \.element.original) { index, page in
                    tile(index, page)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .animation(.default, value: state.pages.map(\.original))
            if !state.pages.isEmpty { addPages }
        }
        .pageSource($source) { model.document.addPages(pages: $0, replaced: []) }
    }

    private func tile(_ index: Int, _ page: DocumentPage) -> some View {
        Button { model.show(page: index) } label: {
            PageTile(model: model, index: index, page: page)
        }
        .buttonStyle(.plain)
        .onDrag {
            draggedPage = page.original
            return NSItemProvider(object: page.original.name as NSString)
        }
        .onDrop(of: [.text], delegate: PageDrop(target: page.original, draggedPage: $draggedPage, isEnabled: state.isIdle, onMove: move))
        .accessibilityLabel(Text(.pageNumber(index + 1)))
        .accessibilityActions {
            if state.isIdle, index > 0 { Button(.moveForward) { move(index, to: index - 1) } }
            if state.isIdle, index < state.pages.count - 1 { Button(.moveBack) { move(index, to: index + 1) } }
        }
    }

    /// The place for more pages at the end of the document.
    private var addPages: some View {
        Menu { PageSourceButtons(source: $source) } label: { Label(.addPage, systemImage: "plus") }
            .buttonStyle(.glass)
            .disabled(!state.isIdle)
            .padding(16)
    }

    private func move(_ page: FilePath, before target: FilePath) {
        let order = state.pages.map(\.original)
        guard let from = order.firstIndex(of: page), let to = order.firstIndex(of: target), from != to else { return }
        move(from, to: to)
    }

    private func move(_ from: Int, to: Int) {
        model.document.movePage(from: Int32(from), to: Int32(to))
    }
}

/// Moves the dragged page as soon as it is above another one.
private struct PageDrop: DropDelegate {
    let target: FilePath
    @Binding var draggedPage: FilePath?
    let isEnabled: Bool
    let onMove: (_ page: FilePath, _ target: FilePath) -> Void

    func validateDrop(info: DropInfo) -> Bool { isEnabled && draggedPage != nil }

    func dropEntered(info: DropInfo) {
        if isEnabled, let draggedPage, draggedPage != target { onMove(draggedPage, target) }
    }

    func dropUpdated(info: DropInfo) -> DropProposal? { DropProposal(operation: .move) }

    func performDrop(info: DropInfo) -> Bool {
        draggedPage = nil
        return true
    }
}
