package io.hildebrandt.slopscanner.route

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The six graded levels of OSM sac_scale, in order from T1 to T6. */
@Serializable
enum class TrailDifficulty {
    HIKING, MOUNTAIN_HIKING, DEMANDING_MOUNTAIN_HIKING, ALPINE_HIKING, DEMANDING_ALPINE_HIKING, DIFFICULT_ALPINE_HIKING;

    val code: String get() = "T${ordinal + 1}"
}

@Serializable
enum class TrailAccess { RESTRICTED, CLOSED, CONDITIONAL }

/** What the map records about this way. An absent tag says nothing about actual conditions on the ground. */
@Serializable
data class TrailInfo(
    val difficulty: TrailDifficulty? = null,
    val viaFerrata: Boolean = false,
    val access: TrailAccess? = null,
    val condition: String? = null,
) {
    val blocked: Boolean get() = access == TrailAccess.CLOSED || access == TrailAccess.RESTRICTED
    val needsWarning: Boolean get() = access != null || viaFerrata || (difficulty != null && difficulty != TrailDifficulty.HIKING)
}

private val RESTRICTED = setOf("private", "restricted", "customers", "delivery", "destination", "agricultural", "forestry", "military", "permit", "use_sidepath")
private val ALLOWED = setOf("yes", "permissive", "designated", "official", "public", "discouraged")
private val CLOSED = setOf("no", "closed")

/** Only decode the tags that matter to people on foot. A large Overpass answer can have thousands of ways. */
@Serializable
internal class TrailTags(
    private val highway: String? = null,
    private val construction: String? = null,
    @SerialName("sac_scale") private val scale: String? = null,
    @SerialName("via_ferrata_scale") private val ferrata: String? = null,
    private val access: String? = null,
    private val foot: String? = null,
    @SerialName("oneway:foot") private val oneWay: String? = null,
    @SerialName("foot:forward") private val footForward: String? = null,
    @SerialName("foot:backward") private val footBackward: String? = null,
    @SerialName("access:forward") private val accessForward: String? = null,
    @SerialName("access:backward") private val accessBackward: String? = null,
    @SerialName("access:conditional") private val accessCondition: String? = null,
    @SerialName("foot:conditional") private val footCondition: String? = null,
    @SerialName("foot:forward:conditional") private val footForwardCondition: String? = null,
    @SerialName("foot:backward:conditional") private val footBackwardCondition: String? = null,
    @SerialName("access:forward:conditional") private val accessForwardCondition: String? = null,
    @SerialName("access:backward:conditional") private val accessBackwardCondition: String? = null,
    @SerialName("opening_hours") private val hours: String? = null,
    private val seasonal: String? = null,
) {
    fun reverseInfo(forward: TrailInfo): TrailInfo? {
        if (oneWay == null && footForward == null && footBackward == null && accessForward == null && accessBackward == null &&
            footForwardCondition == null && footBackwardCondition == null && accessForwardCondition == null && accessBackwardCondition == null
        ) return null
        return info(backwards = true).takeUnless { it == forward }
    }

    fun info(backwards: Boolean = false): TrailInfo {
        // More specific transport modes take precedence, then direction, then conditions within that scope.
        // A plain oneway=yes on a road does not restrict pedestrians.
        val wrongWay = when (oneWay?.trim()?.lowercase()) {
            "yes", "true", "1" -> backwards
            "-1" -> !backwards
            else -> false
        }
        val directedFoot = (if (backwards) footBackward else footForward).rule() ?: "no".takeIf { wrongWay }
        val pedestrian = directedFoot ?: foot.rule()
        val directedAccess = (if (backwards) accessBackward else accessForward).rule()
        val rule = pedestrian ?: directedAccess ?: access.rule()
        val conditions = if (footCondition != null || accessCondition != null || footForwardCondition != null ||
            footBackwardCondition != null || accessForwardCondition != null || accessBackwardCondition != null
        ) {
            val direction = if (backwards) "backward" else "forward"
            buildMap {
                include("foot:$direction:conditional", if (backwards) footBackwardCondition else footForwardCondition)
                if (directedFoot == null) include("foot:conditional", footCondition)
                if (pedestrian == null) {
                    include("access:$direction:conditional", if (backwards) accessBackwardCondition else accessForwardCondition)
                    if (directedAccess == null) include("access:conditional", accessCondition)
                }
            }
        } else emptyMap()
        val condition = describeConditions(conditions, hours, seasonal)
        val underConstruction = highway == "construction"
        val closed = rule in CLOSED || (underConstruction && pedestrian !in ALLOWED)
        val restriction = when {
            // An exception may apply, but its dates, weather and other conditions cannot be inferred here.
            closed && conditions.values.any(::hasException) -> TrailAccess.RESTRICTED
            closed -> TrailAccess.CLOSED
            rule in RESTRICTED -> TrailAccess.RESTRICTED
            condition != null -> TrailAccess.CONDITIONAL
            else -> null
        }
        val difficulty = scale?.trim()?.let { value -> TrailDifficulty.entries.find { it.name.equals(value, ignoreCase = true) } }
        // Older maps also use highway=path with via_ferrata_scale. Even grade 0 is a valid rating.
        val viaFerrata = highway == "via_ferrata" || (underConstruction && construction == "via_ferrata") ||
            (ferrata?.trim()?.toIntOrNull() ?: -1) in 0..6
        return TrailInfo(difficulty, viaFerrata, restriction, condition)
    }
}

private fun String?.rule() = this?.trim()?.lowercase()?.takeIf { it in ALLOWED || it in RESTRICTED || it in CLOSED }

/** A more specific rule already covers an identical condition. Keep distinct or compound conditions with their keys. */
private fun MutableMap<String, String>.include(key: String, text: String?) {
    if (text.isNullOrBlank()) return
    fun predicate(value: String) = value.substringAfter('@', "").trim().takeIf { it.isNotEmpty() && ';' !in value }
    val condition = predicate(text)
    if (condition == null || values.none { predicate(it) == condition }) put(key, text)
}

/** Opening hours and seasons do not lift an explicit foot=no. Only a conditional access value can. */
private fun hasException(text: String): Boolean = text.split(';').any {
    val value = it.substringBefore('@').rule()
    value != null && value !in CLOSED && it.substringAfter('@', "").isNotBlank()
}

private const val MAX_CONDITION_LENGTH = 255
private val SPACES = Regex("""[\p{Z}\p{Cc}\p{Cf}\uFFFE\uFFFF]+""")

/** Keep the original conditions as plain text. They may refer to a season or opening hours at the trail. */
private fun describeConditions(rules: Map<String, String>, hours: String?, seasonal: String?): String? {
    if (rules.isEmpty() && hours == null && seasonal == null) return null
    val parts = buildList {
        for ((key, value) in rules) {
            if (value.isNotBlank()) add(if (rules.size > 1) "$key=$value" else value)
        }
        hours?.takeUnless { it.trim() == "24/7" }?.let { add(it) }
        seasonal?.trim()?.takeUnless { it.isBlank() || it.equals("no", ignoreCase = true) }?.let { add("seasonal=$it") }
    }.map { it.replace(SPACES, " ").trim() }.filter(String::isNotEmpty).distinct()
    if (parts.isEmpty()) return null
    return boundedCondition(parts.joinToString(" · "))
}

internal fun boundedCondition(text: String): String {
    if (text.length <= MAX_CONDITION_LENGTH) return text
    return text.take(MAX_CONDITION_LENGTH - 1).trimEnd { it.isHighSurrogate() || it.isWhitespace() } + "…"
}
