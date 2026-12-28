package io.hildebrandt.slopscanner.route

/**
 * The countries and German states with a map for the search without a network. The [file] is its name in the releases of
 * the repository slopscanner-maps, and [megabytes] tells roughly how much has to be downloaded.
 */
enum class MapArea(internal val file: String, val megabytes: Int) {
    AUSTRIA("austria", 69),
    BELGIUM("belgium", 33),
    LUXEMBOURG("luxembourg", 5),
    NETHERLANDS("netherlands", 45),
    SWITZERLAND("switzerland", 50),
    BADEN_WUERTTEMBERG("baden-wuerttemberg", 52),
    BAVARIA("bayern", 69),
    BERLIN("berlin", 8),
    BRANDENBURG("brandenburg", 20),
    BREMEN("bremen", 2),
    HAMBURG("hamburg", 5),
    HESSE("hessen", 30),
    LOWER_SAXONY("niedersachsen", 37),
    MECKLENBURG_WESTERN_POMERANIA("mecklenburg-vorpommern", 9),
    NORTH_RHINE_WESTPHALIA("nordrhein-westfalen", 51),
    RHINELAND_PALATINATE("rheinland-pfalz", 28),
    SAARLAND("saarland", 5),
    SAXONY("sachsen", 21),
    SAXONY_ANHALT("sachsen-anhalt", 14),
    SCHLESWIG_HOLSTEIN("schleswig-holstein", 12),
    THURINGIA("thueringen", 17);

    val isInGermany: Boolean get() = this >= BADEN_WUERTTEMBERG
}
