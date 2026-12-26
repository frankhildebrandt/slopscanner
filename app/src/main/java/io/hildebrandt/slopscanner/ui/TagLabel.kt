package io.hildebrandt.slopscanner.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentTag

/** All [tags] as the user knows them. */
@Composable
fun tagLabels(tags: Set<DocumentTag>): String = tags.map { stringResource(it.label) }.joinToString()

@get:StringRes
val DocumentTag.label: Int
    get() = when (this) {
        DocumentTag.RECEIPT -> R.string.tag_receipt
        DocumentTag.INVOICE -> R.string.tag_invoice
        DocumentTag.REMINDER -> R.string.tag_reminder
        DocumentTag.OFFER -> R.string.tag_offer
        DocumentTag.ORDER -> R.string.tag_order
        DocumentTag.DELIVERY -> R.string.tag_delivery
        DocumentTag.CONTRACT -> R.string.tag_contract
        DocumentTag.CANCELLATION -> R.string.tag_cancellation
        DocumentTag.WARRANTY -> R.string.tag_warranty
        DocumentTag.FORM -> R.string.tag_form
        DocumentTag.CERTIFICATE -> R.string.tag_certificate
        DocumentTag.IDENTITY -> R.string.tag_identity
        DocumentTag.BUSINESS_CARD -> R.string.tag_business_card
        DocumentTag.BOOK -> R.string.tag_book
        DocumentTag.RECIPE -> R.string.tag_recipe
        DocumentTag.LETTER -> R.string.tag_letter
        DocumentTag.INVITATION -> R.string.tag_invitation
        DocumentTag.MINUTES -> R.string.tag_minutes
        DocumentTag.APPLICATION -> R.string.tag_application
        DocumentTag.SHOPPING_LIST -> R.string.tag_shopping_list
        DocumentTag.TODO_LIST -> R.string.tag_todo_list
        DocumentTag.MENU -> R.string.tag_menu
        DocumentTag.MANUAL -> R.string.tag_manual
        DocumentTag.TICKET -> R.string.tag_ticket
        DocumentTag.FUEL -> R.string.tag_fuel
        DocumentTag.GROCERIES -> R.string.tag_groceries
        DocumentTag.RESTAURANT -> R.string.tag_restaurant
        DocumentTag.TRAVEL -> R.string.tag_travel
        DocumentTag.EVENT -> R.string.tag_event
        DocumentTag.HIKING -> R.string.tag_hiking
        DocumentTag.CAR -> R.string.tag_car
        DocumentTag.HOME -> R.string.tag_home
        DocumentTag.ENERGY -> R.string.tag_energy
        DocumentTag.TELECOM -> R.string.tag_telecom
        DocumentTag.REPAIRS -> R.string.tag_repairs
        DocumentTag.BANK -> R.string.tag_bank
        DocumentTag.INSURANCE -> R.string.tag_insurance
        DocumentTag.TAX -> R.string.tag_tax
        DocumentTag.DONATION -> R.string.tag_donation
        DocumentTag.SALARY -> R.string.tag_salary
        DocumentTag.WORK -> R.string.tag_work
        DocumentTag.PENSION -> R.string.tag_pension
        DocumentTag.HEALTH -> R.string.tag_health
        DocumentTag.PET -> R.string.tag_pet
        DocumentTag.CHILDREN -> R.string.tag_children
        DocumentTag.SCHOOL -> R.string.tag_school
        DocumentTag.UNIVERSITY -> R.string.tag_university
        DocumentTag.CLUB -> R.string.tag_club
        DocumentTag.AUTHORITY -> R.string.tag_authority
        DocumentTag.FINE -> R.string.tag_fine
        DocumentTag.LEGAL -> R.string.tag_legal
    }

@get:DrawableRes
val DocumentTag.icon: Int
    get() = when (this) {
        DocumentTag.RECEIPT, DocumentTag.INVOICE, DocumentTag.REMINDER, DocumentTag.OFFER, DocumentTag.ORDER -> R.drawable.ic_receipt
        DocumentTag.CONTRACT, DocumentTag.CANCELLATION, DocumentTag.FORM, DocumentTag.CERTIFICATE, DocumentTag.MINUTES -> R.drawable.ic_description
        DocumentTag.IDENTITY, DocumentTag.BUSINESS_CARD -> R.drawable.ic_id_card
        DocumentTag.BOOK, DocumentTag.MANUAL -> R.drawable.ic_book
        DocumentTag.RECIPE, DocumentTag.MENU, DocumentTag.RESTAURANT -> R.drawable.ic_restaurant
        DocumentTag.LETTER, DocumentTag.INVITATION -> R.drawable.ic_drafts
        DocumentTag.SHOPPING_LIST, DocumentTag.TODO_LIST -> R.drawable.ic_format_list_bulleted
        DocumentTag.BANK, DocumentTag.TAX, DocumentTag.AUTHORITY -> R.drawable.ic_account_balance
        DocumentTag.TRAVEL, DocumentTag.HIKING -> R.drawable.ic_location_on
        DocumentTag.TELECOM -> R.drawable.ic_call
        else -> R.drawable.ic_label
    }
