import SwiftUI

/// Everything in the document that belongs in a calendar. Below it, the language model can search more closely.
struct EventList: View {
    let model: DocumentModel
    @State private var added: Event?

    private var state: DocumentState { model.state }
    private var canSearch: Bool { !state.hasEventNotes && !state.markdown.allSatisfy(\.isWhitespace) }

    var body: some View {
        List {
            Section {
                ForEach(state.events) { event in EventRow(event: event) { added = event } }
            }
            .listRowBackground(Color.container)
            if state.isIdle {
                if state.events.isEmpty { Text(.noEvents).foregroundStyle(Color.muted).listRowBackground(Color.clear) }
                if canSearch { closerSearch.listRowBackground(Color.clear) }
            }
        }
        .scrollContentBackground(.hidden)
        .sheet(item: $added) { CalendarForm(event: $0).ignoresSafeArea() }
    }

    private var closerSearch: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(.closerSearch)
            if model.installer.state == .ready {
                Button(.searchCloser, action: model.findEvents).glassButton(isProminent: true)
            } else {
                ModelDownload(installer: model.installer)
            }
        }
    }
}

/// An event with all that is known about it. A tap hands it over to the calendar.
private struct EventRow: View {
    let event: Event
    let onAdd: () -> Void

    var body: some View {
        Button(action: onAdd) {
            HStack(spacing: 16) {
                Image(systemName: "calendar").font(.title3).foregroundStyle(Color.accentColor).frame(width: 32)
                VStack(alignment: .leading, spacing: 2) {
                    Text(verbatim: event.title).foregroundStyle(Color.primary)
                    Group {
                        Text(verbatim: event.time)
                        if let place = event.place { Text(verbatim: place) }
                    }
                    .font(.subheadline)
                    .foregroundStyle(Color.muted)
                    Text(.addToCalendar).font(.subheadline).foregroundStyle(Color.accentColor)
                }
                .multilineTextAlignment(.leading)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .contentShape(.rect)
        }
        .buttonStyle(.borderless)
    }
}
