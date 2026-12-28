package io.hildebrandt.slopscanner.route

/**
 * The countries and German states with a map for the search without a network. The [file] is its name in the releases of
 * the repository slopscanner-maps, and [megabytes] tells roughly how much has to be downloaded.
 */
enum class MapArea(internal val file: String, val megabytes: Int) {
    AUSTRIA("austria", 66),
    BELGIUM("belgium", 32),
    LUXEMBOURG("luxembourg", 5),
    NETHERLANDS("netherlands", 44),
    SWITZERLAND("switzerland", 48),
    BADEN_WUERTTEMBERG("baden-wuerttemberg", 50),
    BAVARIA("bayern", 67),
    BERLIN("berlin", 8),
    BRANDENBURG("brandenburg", 19),
    BREMEN("bremen", 3),
    HAMBURG("hamburg", 5),
    HESSE("hessen", 29),
    LOWER_SAXONY("niedersachsen", 36),
    MECKLENBURG_WESTERN_POMERANIA("mecklenburg-vorpommern", 9),
    NORTH_RHINE_WESTPHALIA("nordrhein-westfalen", 50),
    RHINELAND_PALATINATE("rheinland-pfalz", 28),
    SAARLAND("saarland", 5),
    SAXONY("sachsen", 20),
    SAXONY_ANHALT("sachsen-anhalt", 14),
    SCHLESWIG_HOLSTEIN("schleswig-holstein", 12),
    THURINGIA("thueringen", 17);

    val isInGermany: Boolean get() = this >= BADEN_WUERTTEMBERG
}
