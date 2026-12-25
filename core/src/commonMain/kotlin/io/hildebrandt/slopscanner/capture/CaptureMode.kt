package io.hildebrandt.slopscanner.capture

/** How much the camera does on its own. */
enum class CaptureMode {
    /** The user takes every photo. */
    MANUAL,

    /** Takes a photo once a page is as large as possible and still. */
    AUTO,

    /** Also takes care of light, reflections and the angle. */
    ASSISTED,
}

/** What the user can do for a better photo. */
enum class Hint {
    FIND_PAGE,
    MORE_LIGHT,
    CLOSER,
    FARTHER,

    /** The page is lying across. It gets larger if the device does, too. */
    TURN,

    /** The page is seen at an angle, so that its far end is small. */
    FROM_ABOVE,
    REFLECTION,
    HOLD_STILL,

    /** The page has been taken. */
    NEXT_PAGE,
}
