import ScannerCore
import SwiftUI

/// Edits Markdown with buttons for the common formats, so that nobody has to know the syntax.
struct MarkdownEditor: View {
    private typealias MarkedText = ScannerCore.document.TextSelection

    let onEdit: (String) -> Void
    @State private var text: String
    @State private var selection: SwiftUI.TextSelection?

    init(markdown: String, onEdit: @escaping (String) -> Void) {
        self.onEdit = onEdit
        _text = State(initialValue: markdown)
    }

    var body: some View {
        TextEditor(text: $text, selection: $selection)
            .scrollContentBackground(.hidden)
            .padding(.horizontal, 12)
            .onChange(of: text) { onEdit(text) }
            .safeAreaBar(edge: .bottom) { formats }
    }

    private var formats: some View {
        HStack(spacing: 0) {
            format(.formatHeading, "textformat.size") { ScannerCore.document.toggleLinePrefix($0, prefix: "## ") }
            format(.formatBold, "bold") { ScannerCore.document.toggleMarker($0, marker: "**") }
            format(.formatItalic, "italic") { ScannerCore.document.toggleMarker($0, marker: "*") }
            format(.formatList, "list.bullet") { ScannerCore.document.toggleLinePrefix($0, prefix: "- ") }
        }
        .labelStyle(.iconOnly)
        .padding(.horizontal, 8)
        .glassEffect(.regular.interactive())
        .padding(.bottom, 8)
    }

    private func format(_ label: LocalizedStringResource, _ icon: String, change: @escaping (MarkedText) -> MarkedText) -> some View {
        Button { apply(change) } label: { Label(label, systemImage: icon).frame(width: 52, height: 48).contentShape(.rect) }
    }

    /// The shared core counts characters like NSString does.
    private func apply(_ change: (MarkedText) -> MarkedText) {
        let range = NSRange(selectedRange, in: text)
        let result = change(MarkedText(text: text, start: Int32(range.lowerBound), end: Int32(range.upperBound)))
        text = result.text
        let newRange = Range(NSRange(location: Int(result.start), length: Int(result.end - result.start)), in: result.text)
        selection = newRange.map { SwiftUI.TextSelection(range: $0) }
    }

    private var selectedRange: Range<String.Index> {
        guard case let .selection(range) = selection?.indices, range.upperBound <= text.endIndex else { return text.endIndex..<text.endIndex }
        return range
    }
}
