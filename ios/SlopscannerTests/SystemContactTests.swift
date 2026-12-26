import Contacts
import Testing
@testable import Slopscanner

struct SystemContactTests {
    private func contact(name: String?, company: String? = nil) -> CNContact {
        Contact(
            name: name, company: company, jobTitle: "Leiter Vertrieb",
            phones: [ContactPhone(number: "+49 171 5550123", isMobile: true), ContactPhone(number: "+49 221 5550142", isMobile: false)],
            emails: ["jonas@adler.example"], websites: [],
            address: ContactAddress(street: "Seestraße 14", postalCode: "88131", city: "Lindau")
        ).systemContact
    }

    @Test func aNameIsTakenApart() {
        let contact = contact(name: "Dr. Jonas Weber")
        #expect([contact.namePrefix, contact.givenName, contact.familyName] == ["Dr.", "Jonas", "Weber"])
        #expect(contact.contactType == .person)
    }

    @Test func aCompanyAloneIsNoPerson() {
        let contact = contact(name: nil, company: "Adler GmbH")
        #expect(contact.contactType == .organization)
        #expect(contact.organizationName == "Adler GmbH")
    }

    @Test func everythingElseKeepsItsPlace() {
        let contact = contact(name: "Jonas Weber")
        #expect(contact.phoneNumbers.map(\.label) == [CNLabelPhoneNumberMobile, CNLabelWork])
        #expect(contact.emailAddresses.map(\.value) == ["jonas@adler.example"])
        #expect(contact.postalAddresses.first?.value.city == "Lindau")
    }
}
