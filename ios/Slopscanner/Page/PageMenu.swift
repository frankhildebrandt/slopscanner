import SwiftUI

/// What can be done with a page as a whole. The only page of a document cannot be deleted.
struct PageMenu: View {
    let model: DocumentModel
    @State private var source: PageSource?
    @State private var isTurning = false
    @State private var isDeleting = false

    private var page: DocumentPage { model.state.pages[model.openPage] }

    var body: some View {
        Menu {
            Button(.findRoute, systemImage: "point.topleft.down.to.point.bottomright.curvepath") { model.findRoute() }
            Button(.turnPage, systemImage: "rotate.right") { if page.isCorrected { isTurning = true } else { turn() } }
            Menu { PageSourceButtons(source: $source) } label: { Label(.replacePage, systemImage: "arrow.triangle.2.circlepath") }
            if model.state.pages.count > 1 {
                Button(.deletePage, systemImage: "trash", role: .destructive) { isDeleting = true }
            }
        } label: {
            Label(.more, systemImage: "ellipsis")
        }
        .disabled(!model.state.isIdle)
        .pageSource($source) { model.document.addPages(pages: $0, replaced: [page.original]) }
        .alert(.turnPageTitle, isPresented: $isTurning) {
            Button(.turnPage, role: .destructive, action: turn)
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.correctionsLost)
        }
        .alert(.deletePageTitle, isPresented: $isDeleting) {
            Button(.delete, role: .destructive) {
                let original = page.original
                model.destination = nil
                model.document.deletePage(original: original)
            }
            Button(.cancel, role: .cancel) {}
        } message: {
            Text(.deletePageDescription)
        }
    }

    private func turn() {
        model.document.turnPage(original: page.original)
    }
}
