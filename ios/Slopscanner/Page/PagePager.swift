import SwiftUI

/// Turns the pages by swiping.
struct PagePager: View {
    @Bindable var model: DocumentModel

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(spacing: 0) {
                ForEach(Array(model.state.pages.enumerated()), id: \.element.original) { index, page in
                    PageContent(model: model, index: index, page: page)
                        .containerRelativeFrame([.horizontal, .vertical])
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: shownPage)
        .scrollDisabled(!model.state.isIdle)
        .animation(.default, value: model.openPage)
    }

    private var shownPage: Binding<FilePath?> {
        Binding {
            model.state.pages.indices.contains(model.openPage) ? model.state.pages[model.openPage].original : nil
        } set: { original in
            if let index = model.state.pages.firstIndex(where: { $0.original == original }) { model.openPage = index }
        }
    }
}

/// While new pages are prepared or the language model reads, that work takes the place of the page.
private struct PageContent: View {
    let model: DocumentModel
    let index: Int
    let page: DocumentPage

    var body: some View {
        let state = model.state
        if let progress = state.activity.importProgress {
            ImportView(progress: progress)
        } else if model.tab == .photo {
            PagePhoto(model: model, index: index, page: page)
        } else if let reading = state.activity.accurateReading {
            ReadingView(state: state, reading: reading)
        } else if !state.isIdle {
            Color.clear
        } else if model.tab == .rebuilt {
            RebuiltView(page: page, style: state.style, document: model.document)
        } else {
            PageText(model: model, index: index, page: page)
        }
    }
}
