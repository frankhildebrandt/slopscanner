import Contacts

extension Contact {
    /// The same in the form of the contacts on the device.
    var systemContact: CNContact {
        let contact = CNMutableContact()
        let parts = name.flatMap { try? PersonNameComponents($0) }
        contact.namePrefix = parts?.namePrefix ?? ""
        contact.givenName = parts?.givenName ?? ""
        contact.middleName = parts?.middleName ?? ""
        contact.familyName = parts?.familyName ?? ""
        contact.nameSuffix = parts?.nameSuffix ?? ""
        contact.organizationName = company ?? ""
        contact.jobTitle = jobTitle ?? ""
        contact.contactType = name == nil ? .organization : .person
        contact.phoneNumbers = phones.map {
            CNLabeledValue(label: $0.isMobile ? CNLabelPhoneNumberMobile : CNLabelWork, value: CNPhoneNumber(stringValue: $0.number))
        }
        contact.emailAddresses = emails.map { CNLabeledValue(label: CNLabelWork, value: $0 as NSString) }
        contact.urlAddresses = websites.map { CNLabeledValue(label: CNLabelWork, value: $0 as NSString) }
        contact.postalAddresses = [address].compactMap { $0 }.map { CNLabeledValue(label: CNLabelWork, value: $0.systemAddress) }
        return contact
    }
}

private extension ContactAddress {
    var systemAddress: CNPostalAddress {
        let address = CNMutablePostalAddress()
        address.street = street
        address.postalCode = postalCode
        address.city = city
        return address
    }
}
