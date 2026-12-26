import Observation

/// Follows the reminder of a key card and asks for what it needs.
@MainActor
@Observable
final class ReminderModel {
    private(set) var state: ReminderState

    /// Whether iOS would show the reminder.
    private(set) var isAllowed = true
    @ObservationIgnored private let reminder: OpenReminder
    @ObservationIgnored private let access = ReminderAccess()
    @ObservationIgnored private var following: Task<Void, Never>?

    init(reminder: OpenReminder) {
        self.reminder = reminder
        state = reminder.state.value
        let states = reminder.state.asAsyncSequence()
        following = Task { [weak self] in
            do {
                for try await state in states { self?.state = state }
            } catch {}
        }
    }

    deinit { following?.cancel() }

    func turnOn(_ query: String) async {
        if await askForAccess() { reminder.turnOn(query: query) }
    }

    func turnOnHere(_ query: String) async {
        if await askForAccess() { reminder.turnOnHere(query: query) }
    }

    func turnOff() {
        reminder.turnOff()
    }

    /// The user can change their mind in the settings at any time.
    func checkAccess() async {
        if state.place != nil || !isAllowed { isAllowed = await access.isAllowed() }
    }

    private func askForAccess() async -> Bool {
        isAllowed = await access.ask()
        return isAllowed
    }
}
