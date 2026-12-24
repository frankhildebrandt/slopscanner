import SwiftUI

/// Tells what the app is good for as long as there is nothing to show.
struct EmptyLibrary: View {
    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: "text.document")
                .font(.system(size: 96, weight: .light))
                .foregroundStyle(Color.outline)
                .overlay(alignment: .bottomTrailing) {
                    Image(systemName: "bookmark.fill").font(.system(size: 36)).foregroundStyle(Color.highlight)
                }
                .accessibilityHidden(true)
            Text(.emptyTitle).font(.title2)
            Text(.emptyDescription).foregroundStyle(Color.muted).multilineTextAlignment(.center)
        }
        .padding(40)
    }
}
