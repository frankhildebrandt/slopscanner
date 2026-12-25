import SwiftUI

/// Leads to what the app knows about the document, and says what is there.
struct SectionList: View {
    let model: DocumentModel

    private var state: DocumentState { model.state }

    var body: some View {
        let found = state.codes.map(\.content) + state.findings.map(\.text)
        VStack(spacing: 0) {
            row(.findings, icon: "tablecells", destination: .findings, count: found.count) {
                if found.isEmpty { Text(.noFindingsShort) } else { Text(verbatim: found.joined(separator: ", ")) }
            }
            Divider().padding(.horizontal, 16)
            row(.summary, icon: "text.alignleft", destination: .summary) { Text(summaryLabel) }
        }
        .background(Color.container, in: .rect(cornerRadius: 24))
    }

    private var summaryLabel: LocalizedStringResource {
        if state.summary == nil { .summaryMissing } else if state.isSummaryOutdated { .summaryOld } else { .saved }
    }

    private func row(
        _ title: LocalizedStringResource, icon: String, destination: DocumentDestination, count: Int = 0,
        @ViewBuilder description: () -> some View
    ) -> some View {
        let description = description()
        return Button { model.destination = destination } label: {
            HStack(spacing: 14) {
                Image(systemName: icon).font(.title3).foregroundStyle(Color.accentColor).frame(width: 28)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                    description.font(.subheadline).foregroundStyle(Color.muted).lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if count > 0 { Text(count, format: .number).foregroundStyle(Color.muted) }
                Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(Color.muted)
            }
            .padding(16)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}

/// Shows one section of the document on a screen of its own.
struct SectionScreen<Content: View>: View {
    let model: DocumentModel
    let title: LocalizedStringResource
    @ViewBuilder let content: Content

    var body: some View {
        VStack(spacing: 0) {
            ActivityBar(state: model.state)
            content.frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(Color.background)
        .navigationTitle(Text(title))
        .navigationBarTitleDisplayMode(.inline)
        .safeAreaBar(edge: .bottom) { DocumentActionBar(model: model) {} }
    }
}
