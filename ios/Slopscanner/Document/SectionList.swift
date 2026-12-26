import SwiftUI

/// Leads to what the app knows about the document, and says what is there.
struct SectionList: View {
    let model: DocumentModel

    private var state: DocumentState { model.state }

    var body: some View {
        let found = state.codes.map(\.content) + state.findings.map(\.text)
        let events = state.events
        let doubts = state.doubtfulPlaces
        VStack(spacing: 0) {
            if state.isIdle, let first = doubts.first {
                SectionRow(title: .doubts, icon: "questionmark.circle") { model.compare(first) } description: {
                    EmptyView()
                } count: {
                    Text(doubts.count, format: .number)
                        .foregroundStyle(.black)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 2)
                        .background(Color.marker, in: .capsule)
                }
                Divider().padding(.horizontal, 16)
            }
            SectionRow(title: .findings, icon: "tablecells") { model.destination = .findings } description: {
                if found.isEmpty { Text(.noFindings) } else { Text(verbatim: found.joined(separator: ", ")) }
            } count: {
                if !found.isEmpty { Text(found.count, format: .number).foregroundStyle(Color.muted) }
            }
            Divider().padding(.horizontal, 16)
            SectionRow(title: .events, icon: "calendar") { model.destination = .events } description: {
                if events.isEmpty { Text(.noEvents) } else { Text(verbatim: events.map(\.summary).joined(separator: ", ")) }
            } count: {
                if !events.isEmpty { Text(events.count, format: .number).foregroundStyle(Color.muted) }
            }
            Divider().padding(.horizontal, 16)
            SectionRow(title: .summary, icon: "text.alignleft") { model.destination = .summary } description: {
                Text(summaryLabel)
            } count: {
                EmptyView()
            }
            Divider().padding(.horizontal, 16)
            SectionRow(title: .askDocument, icon: "text.bubble") { model.destination = .question } description: {
                if let answer = state.answer { Text(verbatim: answer.question) } else { Text(.ownQuestion) }
            } count: {
                EmptyView()
            }
        }
        .background(Color.container, in: .rect(cornerRadius: 24))
    }

    private var summaryLabel: LocalizedStringResource {
        if state.summary == nil { .summaryMissing } else if model.isSummaryOutdated { .summaryOld } else { .saved }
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
