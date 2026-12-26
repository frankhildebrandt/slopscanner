package io.hildebrandt.slopscanner.contact

import android.content.ContentValues
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Intents.Insert

/**
 * Lets the contacts app create this contact or add it to one that the user picks there. Nothing is saved before the user
 * says so, and Slopscanner itself never gets to see the contacts.
 */
fun Contact.toIntent(): Intent = Intent(Intent.ACTION_INSERT_OR_EDIT)
    .setType(Contacts.CONTENT_ITEM_TYPE)
    .putExtra(Insert.NAME, name)
    .putExtra(Insert.COMPANY, company)
    .putExtra(Insert.JOB_TITLE, jobTitle)
    .putParcelableArrayListExtra(Insert.DATA, ArrayList(rows()))

/** Everything that a contact can have several of. */
private fun Contact.rows(): List<ContentValues> =
    phones.map { row(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER, it.number, if (it.isMobile) Phone.TYPE_MOBILE else Phone.TYPE_WORK) } +
        emails.map { row(Email.CONTENT_ITEM_TYPE, Email.ADDRESS, it, Email.TYPE_WORK) } +
        websites.map { row(Website.CONTENT_ITEM_TYPE, Website.URL, it, Website.TYPE_WORK) } +
        listOfNotNull(address).map {
            val lines = "${it.street}\n${it.postalCode} ${it.city}"
            row(StructuredPostal.CONTENT_ITEM_TYPE, StructuredPostal.FORMATTED_ADDRESS, lines, StructuredPostal.TYPE_WORK)
        }

/** The columns for the value and its type are the same for all kinds of data. */
private fun row(mimeType: String, column: String, value: String, type: Int) = ContentValues().apply {
    put(Data.MIMETYPE, mimeType)
    put(column, value)
    put(Data.DATA2, type)
}
