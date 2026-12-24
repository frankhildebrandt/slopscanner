import SwiftUI

/// Shows a notice for a while. What the app did on its own can be undone.
struct NoticeBar: View {
    let notice: Notice
    let onUndo: () -> Void
    let onShown: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            Text(notice.message).font(.subheadline).frame(maxWidth: .infinity, alignment: .leading)
            if notice.canUndo { Button(.undo) { onUndo(); onShown() }.fontWeight(.semibold) }
        }
        .padding(16)
        .glassEffect(in: .rect(cornerRadius: 24))
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
        .transition(.move(edge: .bottom).combined(with: .opacity))
        .task {
            AccessibilityNotification.Announcement(String(localized: notice.message)).post()
            if (try? await Task.sleep(for: .seconds(10))) != nil { onShown() }
        }
    }
}

private extension Notice {
    var message: LocalizedStringResource {
        switch self {
        case .READ_FAILED: .readingFailed
        case .TRUNCATED: .truncated
        case .READ_AGAIN: .readAgain
        case .IMPORT_FAILED: .importFailed
        case .SPREADS_SPLIT: .spreadsSplit
        }
    }

    var canUndo: Bool { self != .READ_FAILED && self != .IMPORT_FAILED }
}
