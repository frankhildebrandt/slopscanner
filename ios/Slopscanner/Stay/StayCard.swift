import SwiftUI

/// Where and when a stay is, and the reminder that shows its PINs near the hotel.
struct StayCard: View {
    let stay: Stay
    let reminder: ReminderModel
    @Environment(\.scenePhase) private var phase

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 2) {
                (stay.hotel.map { Text(verbatim: $0) } ?? Text(.stay)).font(.headline)
                Text(verbatim: stay.daysText)
            }
            if stay.isOver {
                Text(.stayOver).font(.footnote).foregroundStyle(Color.muted)
            } else if let place = reminder.state.place {
                ActiveReminder(stay: stay, place: place, reminder: reminder)
            } else {
                ReminderForm(stay: stay, reminder: reminder)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .task(id: phase) { if phase == .active { await reminder.checkAccess() } }
    }
}

/// Lets the user check what will be searched for, because a card does not always tell where the hotel is.
private struct ReminderForm: View {
    let reminder: ReminderModel
    @State private var query: String

    init(stay: Stay, reminder: ReminderModel) {
        self.reminder = reminder
        query = stay.address ?? stay.hotel ?? ""
    }

    private var canSearch: Bool { !query.allSatisfy(\.isWhitespace) && !reminder.state.isSearching }

    var body: some View {
        TextField(text: $query) { Text(.stayQuery) }
            .textFieldStyle(.roundedBorder)
            .submitLabel(.search)
            .onSubmit(turnOn)
            .disabled(reminder.state.isSearching)
        ReminderProblems(reminder: reminder)
        Text(.staySends).font(.footnote).foregroundStyle(Color.muted)
        HStack(spacing: 12) {
            Button(.stayRemind, systemImage: "bell", action: turnOn).glassButton(isProminent: true).disabled(!canSearch)
            if reminder.state.isSearching { ProgressView() }
        }
        Button(.stayHere, systemImage: "location") { Task { await reminder.turnOnHere(query) } }
            .buttonStyle(.borderless)
            .disabled(reminder.state.isSearching)
    }

    private func turnOn() {
        guard canSearch else { return }
        Task { await reminder.turnOn(query) }
    }
}

/// Shows which place was found, because a hotel of the same name can be anywhere.
private struct ActiveReminder: View {
    let stay: Stay
    let place: HotelPlace
    let reminder: ReminderModel
    @Environment(\.openURL) private var openURL

    var body: some View {
        if reminder.isAllowed { Text(.stayActive(stay.endText)) }
        ReminderProblems(reminder: reminder)
        if let address = place.address {
            Text(verbatim: address).font(.subheadline)
            Text(verbatim: "© OpenStreetMap contributors").font(.footnote).foregroundStyle(Color.muted)
        } else {
            Text(.stayHerePlace).font(.subheadline)
        }
        ViewThatFits(in: .horizontal) {
            HStack(spacing: 24) { actions }
            VStack(alignment: .leading, spacing: 12) { actions }
        }
        .buttonStyle(.borderless)
    }

    @ViewBuilder private var actions: some View {
        Button(.showOnMap) { if let url = URL(string: place.mapLink) { openURL(url) } }
        Button(.stayStop, action: reminder.turnOff)
    }
}

private struct ReminderProblems: View {
    let reminder: ReminderModel
    @Environment(\.openURL) private var openURL

    var body: some View {
        if let failure = reminder.state.failure { Text(failure.message).font(.subheadline).foregroundStyle(.red) }
        if !reminder.isAllowed {
            Text(.stayDenied).font(.subheadline).foregroundStyle(.red)
            Button(.openSettings) { openURL(URL(string: UIApplication.openSettingsURLString)!) }.buttonStyle(.borderless)
        }
    }
}

private extension ReminderFailure {
    var message: LocalizedStringResource {
        switch self {
        case .CONTAINS_PIN: .stayRemovePin
        case .NOT_FOUND: .stayNotFound
        case .BUSY: .routeBusy
        case .OFFLINE: .stayOffline
        case .SERVICE_FAILED: .routeServiceFailed
        case .LOCATION_UNKNOWN: .stayLocationUnknown
        case .NOT_SAVED: .saveFailed
        }
    }
}
