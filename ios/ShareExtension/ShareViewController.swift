import UIKit

/// Takes photos and PDFs from other apps and opens Slopscanner with them. An extension has too little memory
/// to make pages out of them itself.
final class ShareViewController: UIViewController {
    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        showActivity()
    }

    /// Not earlier, because opening the app needs a window.
    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        Task { await passOn() }
    }

    private func showActivity() {
        let spinner = UIActivityIndicatorView(style: .large)
        spinner.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(spinner)
        NSLayoutConstraint.activate([
            spinner.centerXAnchor.constraint(equalTo: view.centerXAnchor),
            spinner.centerYAnchor.constraint(equalTo: view.centerYAnchor),
        ])
        spinner.startAnimating()
    }

    /// If the app cannot be opened, it finds the files the next time it is used.
    private func passOn() async {
        guard let context = extensionContext else { return }
        do {
            let items = context.inputItems.compactMap { $0 as? NSExtensionItem }
            try SharedFolder.group?.add(await items.flatMap { $0.attachments ?? [] }.saved())
            _ = await view.window?.windowScene?.open(SharedFolder.appURL, options: nil)
            context.completeRequest(returningItems: nil)
        } catch {
            context.cancelRequest(withError: error)
        }
    }
}
