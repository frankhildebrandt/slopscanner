import SwiftUI

/// Lists every way to get the document out of the app. Saving and printing belong to the share sheet of the system.
struct ExportSheet: View {
    let onExport: (ExportChoice) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                row(.file(.ORIGINAL_PDF), "doc.viewfinder", .originalPdf, .originalPdfDescription)
                row(.file(.REBUILT_PDF), "doc.richtext", .rebuiltPdf, .rebuiltPdfDescription)
                row(.formattedPdf, "textformat", .formattedPdf, .formattedPdfDescription)
                row(.file(.WORD), "doc.text", .word, .wordDescription)
                HStack {
                    row(.file(.MARKDOWN), "text.alignleft", .markdown, .markdownDescription)
                    Button(.copy, systemImage: "doc.on.doc") { choose(.copiedText) }.labelStyle(.iconOnly).buttonStyle(.borderless)
                }
            }
            .navigationTitle(Text(.export))
            .navigationBarTitleDisplayMode(.inline)
        }
        .presentationDetents([.fraction(0.65), .large])
    }

    private func row(
        _ choice: ExportChoice, _ icon: String, _ title: LocalizedStringResource, _ description: LocalizedStringResource
    ) -> some View {
        Button { choose(choice) } label: {
            Label {
                VStack(alignment: .leading, spacing: 2) {
                    Text(title).foregroundStyle(Color.primary)
                    Text(description).font(.subheadline).foregroundStyle(Color.muted)
                }
                .multilineTextAlignment(.leading)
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
