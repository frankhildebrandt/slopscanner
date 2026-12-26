import Contacts
import ContactsUI
import SwiftUI

/// Shows what is on a business card. From there, iOS creates a contact or adds everything to one that the user picks.
struct ContactSheet: UIViewControllerRepresentable {
    let contact: Contact
    @Environment(\.dismiss) private var dismiss

    func makeUIViewController(context: Context) -> UINavigationController {
        let controller = CNContactViewController(forUnknownContact: contact.systemContact)
        controller.contactStore = CNContactStore()
        controller.delegate = context.coordinator
        controller.navigationItem.leftBarButtonItem = UIBarButtonItem(systemItem: .close, primaryAction: UIAction { _ in dismiss() })
        return UINavigationController(rootViewController: controller)
    }

    func updateUIViewController(_ controller: UINavigationController, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator { dismiss() } }

    final class Coordinator: NSObject, CNContactViewControllerDelegate {
        private let onDone: () -> Void

        init(onDone: @escaping () -> Void) { self.onDone = onDone }

        func contactViewController(_ controller: CNContactViewController, didCompleteWith contact: CNContact?) { onDone() }
    }
}
