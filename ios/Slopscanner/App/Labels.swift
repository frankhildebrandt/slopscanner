import Foundation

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

extension DocumentState {
    var displayTitle: String { title ?? String(localized: .untitled) }
}

extension FindingKind {
    /// Names many of a kind.
    var label: LocalizedStringResource {
        switch self {
        case .PIN: .pins
        case .PHONE: .phones
        case .EMAIL: .emails
        case .WEBSITE: .websites
        case .ADDRESS: .addresses
        case .IBAN: .bankAccounts
        case .CODE: .qrCodes
        }
    }

    var icon: String {
        switch self {
        case .PIN: "key"
        case .PHONE: "phone"
        case .EMAIL: "envelope"
        case .WEBSITE: "globe"
        case .ADDRESS: "mappin.and.ellipse"
        case .IBAN: "building.columns"
        case .CODE: "qrcode"
        }
    }
}

extension Finding {
    /// What a tap does. A PIN, a bank account and some codes can only be copied.
    var action: LocalizedStringResource {
        switch kind {
        case .PIN: .pin
        case .PHONE: .call
        case .EMAIL: .writeEmail
        case .WEBSITE: .openWebsite
        case .ADDRESS: .showOnMap
        case .IBAN: .bankAccount
        case .CODE: link == nil ? .qrCode : .openCode
        }
    }
}

extension Scan {
    var displayTitle: String { title ?? String(localized: .untitled) }

    var createdOn: Date { Date(timeIntervalSince1970: TimeInterval(createdAt.epochSeconds)) }
}
