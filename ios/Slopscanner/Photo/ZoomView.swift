import SwiftUI

/// Lets the user enlarge something with two fingers or by tapping twice. What is not enlarged leaves swiping to its
/// surroundings. A place that is tapped once is told as if nothing was enlarged, and the scale once it has been changed.
struct ZoomView<Content: View>: UIViewRepresentable {
    var onTap: ((CGPoint) -> Void)?
    var onZoom: ((CGFloat) -> Void)?
    @ViewBuilder let content: Content

    func makeUIView(context: Context) -> UIScrollView {
        let view = UIScrollView()
        view.delegate = context.coordinator
        view.maximumZoomScale = 6
        view.bouncesZoom = true
        view.showsHorizontalScrollIndicator = false
        view.showsVerticalScrollIndicator = false
        view.contentInsetAdjustmentBehavior = .never
        view.addFilling(context.coordinator.host.view)
        view.addGestureRecognizer(context.coordinator.doubleTap)
        if onTap != nil { view.addGestureRecognizer(context.coordinator.singleTap) }
        return view
    }

    func updateUIView(_ view: UIScrollView, context: Context) {
        context.coordinator.host.rootView = content
        context.coordinator.onTap = onTap
        context.coordinator.onZoom = onZoom
    }

    func makeCoordinator() -> ZoomCoordinator<Content> { ZoomCoordinator(content: content) }
}

final class ZoomCoordinator<Content: View>: NSObject, UIScrollViewDelegate {
    private static var doubleTapScale: CGFloat { 2.5 }

    let host: UIHostingController<Content>
    var onTap: ((CGPoint) -> Void)?
    var onZoom: ((CGFloat) -> Void)?
    private(set) lazy var doubleTap: UITapGestureRecognizer = {
        let tap = UITapGestureRecognizer(target: self, action: #selector(toggle))
        tap.numberOfTapsRequired = 2
        return tap
    }()

    /// Waits until it is clear that no second tap follows.
    private(set) lazy var singleTap: UITapGestureRecognizer = {
        let tap = UITapGestureRecognizer(target: self, action: #selector(choose))
        tap.require(toFail: doubleTap)
        return tap
    }()

    init(content: Content) {
        host = UIHostingController(rootView: content)
        host.view.backgroundColor = .clear
        host.safeAreaRegions = []
    }

    func viewForZooming(in view: UIScrollView) -> UIView? { host.view }

    func scrollViewDidEndZooming(_ view: UIScrollView, with content: UIView?, atScale scale: CGFloat) { onZoom?(scale) }

    @objc private func choose(_ tap: UITapGestureRecognizer) { onTap?(tap.location(in: host.view)) }

    /// Enlarges the place that has been tapped or shows everything again.
    @objc private func toggle(_ tap: UITapGestureRecognizer) {
        guard let view = tap.view as? UIScrollView else { return }
        guard view.zoomScale == 1 else { return view.setZoomScale(1, animated: true) }
        let size = CGSize(width: view.bounds.width / Self.doubleTapScale, height: view.bounds.height / Self.doubleTapScale)
        let place = tap.location(in: host.view)
        view.zoom(to: CGRect(x: place.x - size.width / 2, y: place.y - size.height / 2, width: size.width, height: size.height), animated: true)
    }
}

private extension UIScrollView {
    /// The content is as large as the view itself until it is enlarged.
    func addFilling(_ content: UIView) {
        content.translatesAutoresizingMaskIntoConstraints = false
        addSubview(content)
        NSLayoutConstraint.activate([
            content.leadingAnchor.constraint(equalTo: contentLayoutGuide.leadingAnchor),
            content.trailingAnchor.constraint(equalTo: contentLayoutGuide.trailingAnchor),
            content.topAnchor.constraint(equalTo: contentLayoutGuide.topAnchor),
            content.bottomAnchor.constraint(equalTo: contentLayoutGuide.bottomAnchor),
            content.widthAnchor.constraint(equalTo: frameLayoutGuide.widthAnchor),
            content.heightAnchor.constraint(equalTo: frameLayoutGuide.heightAnchor),
        ])
    }
}
