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
        .onDisappear { if model?.destination == nil { model?.close() } }
    }
}

/// What can appear above the overview as well as above a page.
private struct DocumentSheets: ViewModifier {
    @Bindable var model: DocumentModel

    func body(content: Content) -> some View {
        content
            .navigationDestination(item: $model.destination) { destination in
                switch destination {
                case .page: PageScreen(model: model)
                case .findings: SectionScreen(model: model, title: .findings) { FindingsList(state: model.state) }
                case .events: SectionScreen(model: model, title: .events) { EventList(model: model) }
                case .summary: SectionScreen(model: model, title: .summary) { DocumentSummary(model: model) }
                case .question: SectionScreen(model: model, title: .askDocument) { DocumentQuestion(model: model) }
                }
            }
            .sheet(isPresented: $model.isArranging) { ArrangeSheet(model: model) }
            .fullScreenCover(isPresented: $model.findsRoute) {
                if let route = model.route { RouteScreen(model: route, title: model.state.displayTitle) }
            }
            .sheet(isPresented: $model.isEditing) { EditorSheet(model: model) }
            .sheet(item: $model.comparedPlace) { CompareSheet(place: $0, document: model.document) }
            .sheet(isPresented: Binding { model.savedContact != nil } set: { if !$0 { model.savedContact = nil } }) {
                if let contact = model.savedContact { ContactSheet(contact: contact).ignoresSafeArea() }
            }
            .sheet(isPresented: Binding { model.pageForModel != nil } set: { if !$0 { model.pageForModel = nil } }) {
                ModelSheet(installer: model.installer) {
                    guard let page = model.pageForModel else { return }
                    model.pageForModel = nil
                    model.readAccurately(page)
                }
            }
    }
}
