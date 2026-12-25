import SwiftUI

/// A row in a card that leads to a screen of its own and says what is there.
struct SectionRow<Description: View, Count: View>: View {
    let title: LocalizedStringResource
    let icon: String
    let action: () -> Void
    @ViewBuilder let description: Description
    @ViewBuilder let count: Count

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 28)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                    description.font(.subheadline).foregroundStyle(Color.muted).lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                count
                Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(Color.muted)
            }
            .padding(16)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}
