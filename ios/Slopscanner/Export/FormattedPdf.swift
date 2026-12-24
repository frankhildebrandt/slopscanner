import ScannerCore
import WebKit

/// Lays out the text of a document anew and prints it to a PDF.
@MainActor
final class FormattedPdf: NSObject, WKNavigationDelegate {
    private static let pointsPerMillimeter = 72 / 25.4
    private static let margin = 20 * pointsPerMillimeter

    private let view = WKWebView()
    private var loading: CheckedContinuation<Void, any Error>?

    func write(_ markdown: String, on format: PageFormat, name: String) async throws -> URL {
        try await load(ScannerCore.document.MarkdownDocument.shared.toHtmlPage(markdown: markdown))
        let paper = CGRect(
            x: 0, y: 0, width: Double(format.width) * Self.pointsPerMillimeter, height: Double(format.height) * Self.pointsPerMillimeter
        )
        let folder = URL.cachesDirectory.appending(path: "formatted")
        try? FileManager.default.removeItem(at: folder)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let file = folder.appending(path: name).appendingPathExtension("pdf")
        try PagePrinter(content: view.viewPrintFormatter(), paper: paper, margin: Self.margin).pdf().write(to: file)
        return file
    }

    private func load(_ html: String) async throws {
        view.navigationDelegate = self
        try await withCheckedThrowingContinuation { loading = $0; view.loadHTMLString(html, baseURL: nil) }
    }

    func webView(_ view: WKWebView, didFinish navigation: WKNavigation!) {
        loading?.resume()
        loading = nil
    }

    func webView(_ view: WKWebView, didFail navigation: WKNavigation!, withError error: any Error) {
        loading?.resume(throwing: error)
        loading = nil
    }
}

/// Puts the content on as many sheets of paper as it needs.
private final class PagePrinter: UIPrintPageRenderer {
    private let paper: CGRect
    private let margin: CGFloat

    init(content: UIPrintFormatter, paper: CGRect, margin: CGFloat) {
        self.paper = paper
        self.margin = margin
        super.init()
        addPrintFormatter(content, startingAtPageAt: 0)
    }

    override var paperRect: CGRect { paper }
    override var printableRect: CGRect { paper.insetBy(dx: margin, dy: margin) }

    func pdf() -> Data {
        UIGraphicsPDFRenderer(bounds: paper).pdfData { context in
            prepare(forDrawingPages: NSRange(location: 0, length: numberOfPages))
            for page in 0..<numberOfPages {
                context.beginPage()
                drawPage(at: page, in: paper)
            }
        }
    }
}
