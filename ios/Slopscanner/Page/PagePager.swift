import SwiftUI

/// Turns the pages by swiping. While new pages are prepared, that work takes the place of the page.
struct PagePager: View {
    @Bindable var model: DocumentModel

    var body: some View {
        TabView(selection: $model.openPage) {
            ForEach(Array(model.state.pages.enumerated()), id: \.element.original) { index, page in
                ZStack {
                    if let progress = model.state.activity.importProgress {
                        ImportView(progress: progress)
                    } else {
                        PageView(model: model, index: index, page: page)
                    }
                }
                .tag(index)
            }
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
        .scrollDisabled(!model.state.isIdle)
        .animation(.default, value: model.openPage)
    }
}
