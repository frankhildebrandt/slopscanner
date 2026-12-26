import SwiftUI

/// Leads to what the app knows about the document, and says what is there. What has been found is left out if there is
/// nothing. The events, the summary and the question are always there, because this is where the user asks for them.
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
            ForEach(state.contacts, id: \.label) { contact in
                SectionRow(title: .saveContact, icon: "person.text.rectangle") { model.savedContact = contact } description: {
                    Text(verbatim: contact.label)
                } count: {
                    EmptyView()
                }
                Divider().padding(.horizontal, 16)
            }
            ForEach(Array(state.pages.enumerated()), id: \.offset) { index, page in
                if let route = page.route {
                    SectionRow(title: .route, icon: "point.topleft.down.to.point.bottomright.curvepath") { model.showRoute(on: page) } description: {
                        Text(route.result)
                    } count: {
                        if state.pages.count > 1 { Text(.pageNumber(index + 1)).foregroundStyle(Color.muted) }
                    }
                    Divider().padding(.horizontal, 16)
                }
            }
            if !found.isEmpty {
                SectionRow(title: .findings, icon: "tablecells") { model.destination = .findings } description: {
                    Text(verbatim: found.joined(separator: ", "))
                } count: {
                    Text(found.count, format: .number).foregroundStyle(Color.muted)
                }
                Divider().padding(.horizontal, 16)
            }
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
