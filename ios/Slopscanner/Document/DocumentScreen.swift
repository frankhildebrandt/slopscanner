import SwiftUI

/// Opens one scan and closes it again when the user goes back to the library.
struct DocumentScreen: View {
    let scan: OpenScan
    let services: Services
    let onDelete: () -> Void
    @State private var model: DocumentModel?

    var body: some View {
        ZStack {
            Color.background.ignoresSafeArea()
            if let model { DocumentOverview(model: model, onDelete: onDelete).modifier(DocumentSheets(model: model)) }
        }
        .navigationBarTitleDisplayMode(.inline)
        .task { if model == nil { model = DocumentModel(scan: scan, services: services) } }
        .onDisappear { if model?.isPageOpen != true { model?.close() } }
    }
}

/// What can appear above the overview as well as above a page.
private struct DocumentSheets: ViewModifier {
    @Bindable var model: DocumentModel

    func body(content: Content) -> some View {
        content
            .navigationDestination(isPresented: $model.isPageOpen) { PageScreen(model: model) }
            .sheet(item: $model.comparedPlace) { CompareSheet(place: $0, document: model.document) }
            .sheet(isPresented: Binding { model.pageForModel != nil } set: { if !$0 { model.pageForModel = nil } }) {
                ModelSheet(installer: model.installer) {
                    guard let page = model.pageForModel else { return }
                    model.pageForModel = nil
                    model.readAccurately(page)
                }
            }
    }
}
