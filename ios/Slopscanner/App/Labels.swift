import Foundation

extension DocumentKind {
    /// How the user knows a kind of document.
    var label: LocalizedStringResource {
        switch self {
        case .RECEIPT: .kindReceipt
        case .BOOK: .kindBook
        case .RECIPE: .kindRecipe
        case .LETTER: .kindLetter
        case .OTHER: .kindOther
        }
    }
}

extension PageLook {
    var label: LocalizedStringResource {
        switch self {
        case .COLOR: .lookColor
        case .GRAY: .lookGray
        case .BLACK_WHITE: .lookBlackWhite
        case .ORIGINAL: .lookOriginal
        }
    }
}

extension PageFormat {
    var label: LocalizedStringResource {
        .formatSize(title ?? String(localized: .formatBook), Int(width), Int(height))
    }
}

extension PhotoQuality {
    var label: LocalizedStringResource {
        switch self {
        case .FULL: .qualityFull
        case .COMPACT: .qualityCompact
        }
    }

    /// What the choice means for the pictures and the storage.
    var note: LocalizedStringResource {
        switch self {
        case .FULL: .qualityFullNote
        case .COMPACT: .qualityCompactNote
        }
    }
}

extension DocumentState {
    var displayTitle: String { title ?? String(localized: .untitled) }
}
