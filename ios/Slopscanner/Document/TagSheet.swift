import ScannerCore
import SwiftUI

/// Lets the user correct the tags that were recognized. All that there are can be found by their first letter.
struct TagSheet: View {
    let model: DocumentModel
    @Environment(\.dismiss) private var dismiss
    private let choices = DocumentTag.allCases
        .map { (tag: $0, label: String(localized: $0.label)) }
        .sorted { $0.label.localizedStandardCompare($1.label) == .orderedAscending }

    var body: some View {
        let tags = model.state.tagList
        NavigationStack {
            List(choices, id: \.tag) { choice in
                let isOn = tags.contains(choice.tag)
                Button { model.document.toggleTag(tag: choice.tag) } label: {
                    HStack {
                        Text(verbatim: choice.label).foregroundStyle(Color.primary)
                        Spacer()
                        if isOn { Image(systemName: "checkmark").accessibilityHidden(true) }
                    }
                }
                .accessibilityAddTraits(isOn ? .isSelected : [])
            }
            .navigationTitle(Text(.tags))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
        .presentationDetents([.medium, .large])
    }
}
