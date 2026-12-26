package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class ServiceAddressesTest {
    private val usual = ServiceAddresses()

    @Test
    fun `the file can move all services`() {
        val text = "# Services\nplaces=https://places.example.org/search\ntrails=https://trails.example.org:8443/api/interpreter\nspareTrails=https://spare.example.org/api\n"
        val moved = ServiceAddresses("https://places.example.org/search", "https://trails.example.org:8443/api/interpreter", "https://spare.example.org/api")
        assertEquals(moved, parseAddresses(text))
    }

    @Test
    fun `only complete and encrypted addresses are taken`() {
        val strange = listOf(
            "http://example.org/search", "https://", "https://localhost/search", "ftp://example.org", "example.org/search", "",
            "https://user:secret@example.org/search", "https://example.org/search?key=1", "https://example.org/search#part",
            "https://example.org/a b", "https://example.org/search https://other.example.org", "javascript:alert(1)", "file:///etc/hosts",
            "https://example.org:0/search", "https://example.org:65536/search", "https://-places.example.org", "https://places-.example.org",
        )
        for (address in strange) assertEquals(usual, parseAddresses("places=$address\ntrails=$address\nspareTrails=$address\n"), address)
    }

    @Test
    fun `one strange address leaves the other one alone and nothing else is read`() {
        val addresses = parseAddresses("places=http://example.org\ntrails=https://trails.example.org/api\ntimeout=0\nagent=x\n")
        assertEquals(usual.copy(trails = "https://trails.example.org/api"), addresses)
    }

    @Test
    fun `without the file the usual services are asked`() = runTest {
        assertEquals(usual, answering("Not Found", status = 404).findAddresses())
        assertEquals(usual, answering("<html>Sign in to this network</html>").findAddresses())
        assertEquals(usual, answering(null).findAddresses())
        assertEquals(usual, FakeWeb { _, _ -> throw IOException("offline") }.findAddresses())
        assertEquals(usual, FakeWeb { _, _ -> awaitCancellation() }.findAddresses())
    }
}
