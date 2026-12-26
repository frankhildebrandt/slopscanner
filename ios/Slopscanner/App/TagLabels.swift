import Foundation

extension [DocumentTag] {
    /// All tags as the user knows them, or nil if there are none.
    var label: String? { isEmpty ? nil : map { String(localized: $0.label) }.joined(separator: ", ") }
}

extension DocumentTag {
    var label: LocalizedStringResource {
        switch self {
        case .RECEIPT: .tagReceipt
        case .INVOICE: .tagInvoice
        case .REMINDER: .tagReminder
        case .OFFER: .tagOffer
        case .ORDER: .tagOrder
        case .DELIVERY: .tagDelivery
        case .CONTRACT: .tagContract
        case .CANCELLATION: .tagCancellation
        case .WARRANTY: .tagWarranty
        case .FORM: .tagForm
        case .CERTIFICATE: .tagCertificate
        case .IDENTITY: .tagIdentity
        case .BUSINESS_CARD: .tagBusinessCard
        case .BOOK: .tagBook
        case .RECIPE: .tagRecipe
        case .LETTER: .tagLetter
        case .INVITATION: .tagInvitation
        case .MINUTES: .tagMinutes
        case .APPLICATION: .tagApplication
        case .SHOPPING_LIST: .tagShoppingList
        case .TODO_LIST: .tagTodoList
        case .MENU: .tagMenu
        case .MANUAL: .tagManual
        case .TICKET: .tagTicket
        case .FUEL: .tagFuel
        case .GROCERIES: .tagGroceries
        case .RESTAURANT: .tagRestaurant
        case .TRAVEL: .tagTravel
        case .EVENT: .tagEvent
        case .HIKING: .tagHiking
        case .CAR: .tagCar
        case .HOME: .tagHome
        case .ENERGY: .tagEnergy
        case .TELECOM: .tagTelecom
        case .REPAIRS: .tagRepairs
        case .BANK: .tagBank
        case .INSURANCE: .tagInsurance
        case .TAX: .tagTax
        case .DONATION: .tagDonation
        case .SALARY: .tagSalary
        case .WORK: .tagWork
        case .PENSION: .tagPension
        case .HEALTH: .tagHealth
        case .PET: .tagPet
        case .CHILDREN: .tagChildren
        case .SCHOOL: .tagSchool
        case .UNIVERSITY: .tagUniversity
        case .CLUB: .tagClub
        case .AUTHORITY: .tagAuthority
        case .FINE: .tagFine
        case .LEGAL: .tagLegal
        }
    }

    var icon: String {
        switch self {
        case .RECEIPT, .INVOICE, .REMINDER, .OFFER, .ORDER: "receipt"
        case .CONTRACT, .CANCELLATION, .FORM, .CERTIFICATE, .MINUTES: "text.document"
        case .IDENTITY, .BUSINESS_CARD: "person.text.rectangle"
        case .BOOK, .MANUAL: "book.closed"
        case .RECIPE, .MENU, .RESTAURANT: "fork.knife"
        case .LETTER, .INVITATION: "envelope.open"
        case .SHOPPING_LIST, .TODO_LIST: "list.bullet"
        case .BANK, .TAX, .AUTHORITY: "building.columns"
        case .TRAVEL, .HIKING: "mappin.and.ellipse"
        case .TELECOM: "phone"
        default: "tag"
        }
    }
}
