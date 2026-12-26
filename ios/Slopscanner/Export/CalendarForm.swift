import EventKitUI
import SwiftUI

/// The form of the system for a new event with everything filled in. The user checks and saves it there. It runs outside
/// of the app, so the app needs no permission for the calendar.
struct CalendarForm: UIViewControllerRepresentable {
    let event: Event
    @Environment(\.dismiss) private var dismiss

    func makeUIViewController(context: Context) -> EKEventEditViewController {
        let store = EKEventStore()
        let form = EKEventEditViewController()
        form.eventStore = store
        form.event = EKEvent(event, in: store)
        form.editViewDelegate = context.coordinator
        return form
    }

    func updateUIViewController(_ form: EKEventEditViewController, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator(onEnd: { dismiss() }) }

    final class Coordinator: NSObject, EKEventEditViewDelegate {
        private let onEnd: () -> Void

        init(onEnd: @escaping () -> Void) {
            self.onEnd = onEnd
        }

        func eventEditViewController(_ controller: EKEventEditViewController, didCompleteWith action: EKEventEditViewAction) {
            onEnd()
        }
    }
}

private extension EKEvent {
    /// Every event needs an end here. If it is not known, it is an hour later.
    convenience init(_ event: Event, in store: EKEventStore) {
        self.init(eventStore: store)
        title = event.title
        location = event.place
        notes = event.note
        isAllDay = event.isAllDay
        startDate = event.start
        endDate = event.lastMoment ?? event.start.addingTimeInterval(3600)
    }
}
