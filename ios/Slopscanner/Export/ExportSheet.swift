import SwiftUI

/// Lists every way to get the document out of the app. Saving and printing belong to the share sheet of the system.
struct ExportSheet: View {
    let onExport: (ExportChoice) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                row(.file(.ORIGINAL_PDF), "doc.viewfinder", .originalPdf)
                row(.file(.REBUILT_PDF), "doc.richtext", .rebuiltPdf)
                row(.formattedPdf, "textformat", .formattedPdf)
                row(.file(.WORD), "doc.text", .word)
                HStack {
                    row(.file(.MARKDOWN), "text.alignleft", .markdown)
                    Button(.copy, systemImage: "doc.on.doc") { choose(.copiedText) }.labelStyle(.iconOnly).buttonStyle(.borderless)
                }
            }
            .navigationTitle(Text(.export))
            .navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents([.medium, .large])
    }

    private func row(_ choice: ExportChoice, _ icon: String, _ title: LocalizedStringResource) -> some View {
        Button { choose(choice) } label: {
            Label {
                Text(title)
                    .foregroundStyle(Color.primary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(.rect)
            } icon: {
                Image(systemName: icon)
            }
        }
        .buttonStyle(.borderless)
    }

    private func choose(_ choice: ExportChoice) {
        dismiss()
        onExport(choice)
    }
}
