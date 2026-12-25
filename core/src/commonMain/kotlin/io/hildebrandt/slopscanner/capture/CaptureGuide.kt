package io.hildebrandt.slopscanner.capture

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.recognition.PageCorners

/** A page of A4 gets at least 190 dpi if it fills this much of a photo of 12 megapixels that is as narrow as a phone. */
private const val MIN_FILL = 0.85

/** How far a page may move between two pictures, as a share of the picture. */
private const val MAX_MOVE = 0.012
private const val STILL_MILLIS = 600L

/** Once a page was out of sight for so long, whatever comes next is taken, even if it looks the same. */
private const val GONE_MILLIS = 700L

/** Below this light, photos get noisy or blurred. */
private const val MIN_LIGHT = 5.5

/** The camera needs a moment to adjust to the light after it is opened or the lamp is turned on. */
private const val DARK_MILLIS = 700L

/** Shorter than this a hint only flickers. */
private const val MIN_HINT_MILLIS = 350L

/**
 * What to do now. The [corners] of the page are shares of the width and the height of the picture. If the app
 * [takesPhoto], it does so right away. [needsLamp] is true from the moment on that it gets too dark.
 */
class Guidance(val hint: Hint?, val corners: PageCorners?, val takesPhoto: Boolean, val needsLamp: Boolean)

/** Watches the pictures of the camera and leads the user to the best photo of every page. Not safe for several threads. */
class CaptureGuide internal constructor(private val findPage: (Pixels) -> SeenPage?) {
    constructor() : this(Pixels::seePage)

    private val stillness = Streak()
    private val absence = Streak()
    private val darkness = Streak()
    private val otherHint = Streak()
    private var lastPage: SeenPage? = null
    private var takenPage: Imprint? = null
    private var hint: Hint? = null
    private var needsLamp = false

    fun follow(view: CameraView, mode: CaptureMode): Guidance {
        val page = findPage(view.picture)
        val isDark = darkness.follow(view.light != null && view.light < MIN_LIGHT, view.millis) >= DARK_MILLIS
        val isStill = stillness.follow(view.isFocused && page.isWhereItWas(), view.millis) >= STILL_MILLIS
        if (absence.follow(page == null, view.millis) >= GONE_MILLIS) takenPage = null
        lastPage = page
        needsLamp = mode == CaptureMode.ASSISTED && (needsLamp || isDark)
        val problem = findProblem(page, view, isDark, mode)
        val takesPhoto = mode != CaptureMode.MANUAL && problem == null && isStill
        if (takesPhoto) photoTaken()
        showCalmly(if (mode == CaptureMode.MANUAL) null else problem ?: Hint.HOLD_STILL, view.millis)
        return Guidance(hint, page?.corners, takesPhoto, needsLamp)
    }

    /** The page in sight is not taken again on its own. */
    fun photoTaken() {
        takenPage = lastPage?.imprint
    }

    /** The last photo is not wanted, so that its page may be taken again. */
    fun photoDiscarded() {
        takenPage = null
    }

    /** What the user has to change first. Null if the page only has to stay where it is. */
    private fun findProblem(page: SeenPage?, view: CameraView, isDark: Boolean, mode: CaptureMode): Hint? {
        val isAssisted = mode == CaptureMode.ASSISTED
        val isClosest = view.isAtNearLimit && page?.isFoundInPhoto == true
        return when {
            isAssisted && isDark -> Hint.MORE_LIGHT
            page == null -> Hint.FIND_PAGE
            takenPage?.showsSamePageAs(page.imprint) == true -> Hint.NEXT_PAGE
            page.isCutOff || view.isAtNearLimit && !view.isFocused -> Hint.FARTHER
            page.isWide && !isClosest -> Hint.TURN
            page.fill < MIN_FILL && !isClosest -> Hint.CLOSER
            isAssisted && page.isSlanted -> Hint.FROM_ABOVE
            isAssisted && page.hasReflection -> Hint.REFLECTION
            else -> null
        }
    }

    private fun SeenPage?.isWhereItWas(): Boolean = this != null && lastPage?.let { distanceTo(it) < MAX_MOVE } == true

    /** Changes the hint only if the [next] one lasts. */
    private fun showCalmly(next: Hint?, now: Long) {
        val isOverdue = otherHint.follow(next != hint, now) >= MIN_HINT_MILLIS
        if (next == null || hint == null || isOverdue) {
            hint = next
            otherHint.follow(isCase = false, now)
        }
    }
}
