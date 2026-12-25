import SwiftUI

/// Turns the pages by swiping.
struct PagePager: View {
    @Bindable var model: DocumentModel

    var body: some View {
        TabView(selection: $model.openPage) {
            ForEach(Array(model.state.pages.enumerated()), id: \.element.original) { index, page in
                PageContent(model: model, index: index, page: page).tag(index)
            }
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
        .scrollDisabled(!model.state.isIdle)
        .animation(.default, value: model.openPage)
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
        } else if state.activity.fastPage != nil {
            Color.clear
        } else if model.tab == .rebuilt {
            RebuiltView(page: page, style: state.style, document: model.document)
        } else {
            PageText(model: model, index: index, page: page)
        }
    }
}
