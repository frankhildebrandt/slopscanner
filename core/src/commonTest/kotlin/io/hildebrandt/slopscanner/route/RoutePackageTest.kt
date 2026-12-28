package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newFolder
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.SYSTEM
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val NAMES = "Biberkopf\t4660000\t840000\nOber Biberalp\t4655000\t841000\t4700000\t900000\nУри\t4680000\t860000\n"

/** A package is a ZIP file in the app, but here its entries are the files in a [folder]. */
private class Entries(private val folder: Path) : ForwardingFileSystem(SYSTEM) {
    override fun onPathParameter(path: Path, functionName: String, parameterName: String): Path =
        folder.resolve(path.relativeTo(path.root ?: return folder / path))
}

class RoutePackageTest {
    private val folder = newFolder()
    private val entries: FileSystem = Entries(folder)
    private val area = Area(46.52, 8.38, 46.58, 8.42)

    @Test
    fun `names are found even if they are misread`() = runTest {
        FileSystem.SYSTEM.write(folder / "names.txt") { writeUtf8(NAMES) }
        val places = PackedPlaces(entries)
        for (read in listOf("Biberkopf", "BIBERKOPF", "Bibérkopf", "Biberkoof")) {
            assertEquals(listOf(GeoPoint(46.6, 8.4)), places.find(read), read)
        }
        assertEquals(listOf(GeoPoint(46.55, 8.41), GeoPoint(47.0, 9.0)), places.find("GOberbiberalb"))
        for (read in listOf("Biber", "Biberhorn", "Урс")) assertEquals(emptyList(), places.find(read), read)
    }

    @Test
    fun `trails are read from all cells in the area`() = runTest {
        cell(167, 930, 3, 4_000, 2_000, 1_000, 500, 100, -50)
        cell(168, 931, 2, 0, 0, 10, 10, 2, 300, 300, -5, 5)
        cell(170, 931, 2, 0, 0, 10, 10)
        assertEquals(
            listOf(
                listOf(GeoPoint(46.52, 8.39), GeoPoint(46.525, 8.4), GeoPoint(46.5245, 8.401)),
                listOf(GeoPoint(46.55, 8.4), GeoPoint(46.5501, 8.4001)),
                listOf(GeoPoint(46.553, 8.403), GeoPoint(46.55305, 8.40295)),
            ),
            PackedTrails(entries).findTrails(area).map { it.points },
        )
    }

    @Test
    fun `an area without cells has no trails`() = runTest { assertEquals(emptyList(), PackedTrails(entries).findTrails(area)) }

    @Test
    fun `an area that is too large is refused`() = runTest {
        val failure = assertFailsWith<RouteException> { PackedTrails(entries).findTrails(Area(46.0, 7.0, 47.0, 8.0)) }.failure
        assertEquals(RouteFailure.TOO_LARGE, failure)
    }

    /** Writes numbers as build.py in the repository slopscanner-maps does. The number of points has a sign bit like all others. */
    private fun cell(x: Int, y: Int, vararg numbers: Int) {
        val bytes = Buffer()
        for (number in numbers) {
            var rest = (number shl 1) xor (number shr 31)
            while (rest > 127) {
                bytes.writeByte(rest and 127 or 128)
                rest = rest ushr 7
            }
            bytes.writeByte(rest)
        }
        FileSystem.SYSTEM.createDirectories(folder / "trails")
        FileSystem.SYSTEM.write(folder / "trails" / "${x}_$y") { writeAll(bytes) }
    }
}
