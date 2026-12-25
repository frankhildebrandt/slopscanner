package io.hildebrandt.slopscanner.route

const val CREDIT_URL = "https://www.openstreetmap.org/copyright"
const val LICENSE_URL = "https://opendatacommons.org/licenses/odbl/1-0/"

/** Where anybody can report a mistake in the trails. Those who run the free services want this link to be shown. */
const val FIX_URL = "https://www.openstreetmap.org/fixthemap"

/** Tells where the trails of a route come from. It has to go along with every route that is passed on, whatever the language of the app. */
const val TRAIL_CREDIT = "Route reconstructed from a user-provided map image. Route geometry matched against OpenStreetMap data. " +
    "Map data © OpenStreetMap contributors, available under the Open Database License (ODbL) 1.0. $CREDIT_URL"
