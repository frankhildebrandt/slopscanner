package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.document.today
import io.hildebrandt.slopscanner.route.FakeWeb
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.route.WebAnswer
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.session.Scanner
import io.hildebrandt.slopscanner.session.UnusedPlatform
import io.hildebrandt.slopscanner.session.awaitChanges
import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.writeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

private const val ADLER = """[{"lat":"47.5","lon":"9.7","display_name":"Hotel Adler, Seestraße 14, Lindau"}]"""

@OptIn(ExperimentalCoroutinesApi::class)
class StayRemindersTest {
    private val id = Clock.System.now().toEpochMilliseconds().toString()
    private val folder = newFolder()
    private val photo = folder / "scans" / id / "0001.jpg"
    private val watched = Channel<List<StayReminder>>(Channel.UNLIMITED)
    private var answer: () -> WebAnswer = { WebAnswer(200, ADLER) }
    private var measured: MeasuredPlace? = null
    private val web = FakeWeb { address, _ -> if ("search" in address) answer() else throw IOException("offline") }
    private val scanner by lazy { Scanner(folder, folder / "cache", UnusedPlatform.create(web = web, watcher = Watcher(watched), deviceLocator = Locator { measured })) }

    @BeforeTest
    fun createScan() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        files.createDirectories(folder / "scans" / id)
        photo.writeText("photo")
        (folder / "scans" / id / "0001.md").writeText("Hotel Adler\nPIN: 4711\nZimmer 204")
        (folder / "scans" / id / "0001.codes.properties").writeText("# none\n")
    }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    private fun TestScope.openReminder() = OpenDocument(id, scanner, backgroundScope).openReminder()

    @Test
    fun `the reminder follows the text and ends with the scan`() = runTest {
        backgroundScope.launch { scanner.stayReminders.follow() }
        assertEquals(emptyList(), watched.receive())

        openReminder().turnOn(" Hotel Adler Lindau ")
        val reminder = watched.receive().single()
        assertEquals(listOf(id, "Hotel Adler", listOf("4711"), GeoPoint(47.5, 9.7)), reminder.run { listOf(scanId, title, stay.pins, place.point) })

        scanner.scans.saveText(id, photo, "Hotel Adler\nPIN: 4712", "", emptySet())
        assertEquals(listOf("4712"), watched.receive().single().stay.pins)

        scanner.scans.delete(id)
        assertEquals(emptyList(), watched.receive())
    }

    @Test
    fun `only the name of the hotel is sent`() = runTest {
        openReminder().run { turnOn("Hotel Adler, Lindau"); state.first { it.place != null } }
        assertEquals("https://nominatim.openstreetmap.org/search?q=Hotel%20Adler%2C%20Lindau&format=jsonv2&limit=40", web.requests.last())
        assertTrue(web.requests.none { "4711" in it || "204" in it })
    }

    @Test
    fun `a pasted PIN or the number on the card stops the lookup before any request`() = runTest {
        val reminder = openReminder()
        for (query in listOf(
            "Hotel Adler PIN: 580146, Lindau", "Türcode 1234, 88131 Lindau", "Door code: *580146# London",
            "Código de acceso 3947 Madrid", "4711 Lindau", "Hotel Adler 4 7 1 1#", "PIN 58-01-46,88131 Lindau", "Hotel Post PIN 580146",
            "Hotel Adler 47-11", "Hotel 12 47 11 Lindau", "Hotel Adler 4\u202f7\u202f1\u202f1", "Hotel Adler 47‑11",
        )) {
            reminder.turnOn(query)
            assertEquals(ReminderState(failure = ReminderFailure.CONTAINS_PIN), reminder.state.first { !it.isSearching }, query)
            assertTrue(web.requests.isEmpty())
        }

        reminder.turnOn("Seestraße 1267, 47110 Lindau")
        val place = reminder.state.first { !it.isSearching }.place
        assertEquals("Seestraße 1267, 47110 Lindau", place?.query)
        assertTrue("1267%2C%2047110%20Lindau" in web.requests.last())
    }

    @Test
    fun `a corrected PIN is protected as soon as the edit is visible`() = runTest {
        val document = OpenDocument(id, scanner, backgroundScope)
        val reminder = document.openReminder()
        document.state.first { it.isIdle }
        document.edit(photo, "Hotel Adler\nPIN: 5629")
        reminder.turnOn("5629 Lindau")
        assertEquals(ReminderFailure.CONTAINS_PIN, reminder.state.first { !it.isSearching }.failure)
        assertTrue(web.requests.isEmpty())
        scanner.awaitChanges()
    }

    @Test
    fun `the user can be reminded where they are without sending anything`() = runTest {
        scanner.scans.saveText(id, photo, "Zugangscode: 4711\nZimmer 204", "", emptySet())
        measured = MeasuredPlace(GeoPoint(47.5, 9.7), accuracy = 30.0)
        openReminder().run { turnOnHere(" "); state.first { it.place != null } }
        assertEquals(HotelPlace("", address = null, GeoPoint(47.5, 9.7)), scanner.stayReminders.find(id)?.place)
        assertNull(scanner.stayReminders.find(id)?.title)
        assertEquals(emptyList(), web.requests)
    }

    @Test
    fun `nobody is reminded where they only might be`() = runTest {
        for (place in listOf(null, MeasuredPlace(GeoPoint(47.5, 9.7), accuracy = 900.0))) {
            measured = place
            val reminder = openReminder()
            reminder.turnOnHere("Hotel Adler")
            assertEquals(ReminderState(failure = ReminderFailure.LOCATION_UNKNOWN), reminder.state.first { it.failure != null })
        }
    }

    @Test
    fun `a reminder is kept until it is turned off`() = runTest {
        openReminder().run { turnOn("Hotel Adler"); state.first { it.place != null } }
        val reopened = openReminder()
        assertEquals("Hotel Adler, Seestraße 14, Lindau", reopened.state.first { it.place != null }.place?.address)
        assertEquals(id, scanner.stayReminders.find(id)?.scanId)
        reopened.turnOff()
        reopened.state.first { it.place == null }
        assertNull(scanner.stayReminders.find(id))
    }

    @Test
    fun `nobody is reminded of a stay that is over`() = runTest {
        openReminder().run { turnOn("Hotel Adler"); state.first { it.place != null } }
        scanner.scans.saveText(id, photo, "Hotel Adler\nPIN: 4711\nbis 02.01.${today().year - 1}", "", emptySet())
        assertNull(scanner.stayReminders.find(id))
    }

    @Test
    fun `a failure tells what to do next`() = runTest {
        val answers = mapOf<ReminderFailure, () -> WebAnswer>(
            ReminderFailure.NOT_FOUND to { WebAnswer(200, "[]") }, ReminderFailure.BUSY to { WebAnswer(429, null) },
            ReminderFailure.SERVICE_FAILED to { WebAnswer(500, null) }, ReminderFailure.OFFLINE to { throw IOException("offline") },
        )
        for ((failure, given) in answers) {
            answer = given
            val reminder = openReminder()
            reminder.turnOn("Hotel $failure")
            assertEquals(ReminderState(failure = failure), reminder.state.first { it.failure != null })
        }
    }
}

private class Watcher(private val watched: Channel<List<StayReminder>>) : PlaceWatcher {
    override suspend fun watch(reminders: List<StayReminder>) = watched.send(reminders)
}

private class Locator(private val measure: () -> MeasuredPlace?) : DeviceLocator {
    override suspend fun locate(): MeasuredPlace? = measure()
}
