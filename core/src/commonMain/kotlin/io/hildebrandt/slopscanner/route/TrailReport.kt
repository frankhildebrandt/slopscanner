package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** The same section number appears on the photo, in the list and at its waypoint in the exported track. */
class TrailSection internal constructor(
    val number: Int,
    val fromMeters: Double,
    val toMeters: Double,
    val info: TrailInfo,
    val start: Corner?,
    val point: GeoPoint?,
) {
    val isPoint: Boolean get() = fromMeters == toMeters
}

/** Distances follow the track, including any gaps. Missing grades never imply easy terrain. */
class TrailReport internal constructor(parts: List<RoutePart>) {
    val highestDifficulty: TrailDifficulty? = parts.mapNotNull { it.info.difficulty }.maxOrNull()
    val access: TrailAccess? = parts.fold<RoutePart, TrailAccess?>(null) { current, part -> strongestAccess(current, part.info.access) }
    val hasRestrictions: Boolean get() = access != null
    val hasBlocked: Boolean get() = access == TrailAccess.CLOSED || access == TrailAccess.RESTRICTED
    val hasViaFerrata: Boolean = parts.any { it.info.viaFerrata }
    val sections: List<TrailSection> = buildList {
        var distance = 0.0
        var i = 0
        while (i < parts.size) {
            val first = parts[i]
            val from = distance
            distance += first.meters
            i++
            if (!first.info.needsWarning) continue
            // A tap on an otherwise unchanged trail is not a new warning. A gap or a later return is.
            while (i < parts.size && parts[i].info == first.info && parts[i - 1].points.lastOrNull() == parts[i].points.firstOrNull()) {
                distance += parts[i].meters
                i++
            }
            add(TrailSection(size + 1, from, distance, first.info, first.line.firstOrNull(), first.points.firstOrNull()))
        }
    }
    val hasWarnings: Boolean get() = sections.isNotEmpty()
}

/** Localized names supplied by the apps, shared by the map, the list and GPX. Each grade includes its SAC code. */
class TrailLabels(
    private val closed: String,
    private val restricted: String,
    private val conditional: String,
    private val ferrata: String,
    private val hiking: String,
    private val mountain: String,
    private val demandingMountain: String,
    private val alpine: String,
    private val demandingAlpine: String,
    private val difficultAlpine: String,
) {
    fun grade(difficulty: TrailDifficulty): String = when (difficulty) {
        TrailDifficulty.HIKING -> hiking
        TrailDifficulty.MOUNTAIN_HIKING -> mountain
        TrailDifficulty.DEMANDING_MOUNTAIN_HIKING -> demandingMountain
        TrailDifficulty.ALPINE_HIKING -> alpine
        TrailDifficulty.DEMANDING_ALPINE_HIKING -> demandingAlpine
        TrailDifficulty.DIFFICULT_ALPINE_HIKING -> difficultAlpine
    }

    fun describe(info: TrailInfo): String = listOfNotNull(
        when (info.access) {
            TrailAccess.CLOSED -> closed
            TrailAccess.RESTRICTED -> restricted
            TrailAccess.CONDITIONAL -> conditional
            null -> null
        },
        ferrata.takeIf { info.viaFerrata },
        info.difficulty?.let(::grade),
    ).joinToString(" · ")
}
