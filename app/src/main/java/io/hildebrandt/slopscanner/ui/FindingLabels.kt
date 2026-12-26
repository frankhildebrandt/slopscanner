package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind

@get:DrawableRes
val FindingKind.icon: Int
    get() = when (this) {
        FindingKind.PIN -> R.drawable.ic_key
        FindingKind.PHONE -> R.drawable.ic_call
        FindingKind.EMAIL -> R.drawable.ic_mail
        FindingKind.WEBSITE -> R.drawable.ic_language
        FindingKind.ADDRESS -> R.drawable.ic_location_on
        FindingKind.IBAN -> R.drawable.ic_account_balance
        FindingKind.CODE -> R.drawable.ic_qr_code
    }

/** Names many of a kind. */
@get:StringRes
val FindingKind.label: Int
    get() = when (this) {
        FindingKind.PIN -> R.string.pins
        FindingKind.PHONE -> R.string.phones
        FindingKind.EMAIL -> R.string.emails
        FindingKind.WEBSITE -> R.string.websites
        FindingKind.ADDRESS -> R.string.addresses
        FindingKind.IBAN -> R.string.bank_accounts
        FindingKind.CODE -> R.string.qr_codes
    }

/** What a tap does. A PIN, a bank account and some codes can only be copied. */
@get:StringRes
val Finding.action: Int
    get() = when (kind) {
        FindingKind.PIN -> R.string.pin
        FindingKind.PHONE -> R.string.call
        FindingKind.EMAIL -> R.string.write_email
        FindingKind.WEBSITE -> R.string.open_website
        FindingKind.ADDRESS -> R.string.show_on_map
        FindingKind.IBAN -> R.string.bank_account
        FindingKind.CODE -> if (link == null) R.string.qr_code else R.string.open_code
    }
