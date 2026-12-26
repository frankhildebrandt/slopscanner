package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** How many points of the line are compared with the trails. */
private const val SAMPLES = 160

/** How far the line may be turned, in degrees, and enlarged, and how many steps are tried for both. */
private const val MAX_TURN = 4.0
private const val MAX_STRETCH = 0.08
private const val STEPS = 9

/** How many steps the line is moved in each direction. */
private const val SHIFTS = 61

/** The further the line is moved, the better it has to fit, as a share of the largest distance that counts. */
private const val SHIFT_COST = 0.15

/** The best results of the coarse search from which the fine one starts, and how far they are apart, as a share of the reach. */
private const val STARTS_PER_SHAPE = 4
private const val MAX_STARTS = 12
private const val START_DISTANCE = 0.12

/** The fine search ends with steps of one meter. */
private const val SMALLEST_STEP = 1.0

/** A position of the line and the mean distance from the trails there, in meters. */
private class Fit(val position: Similarity, val middle: Corner, val cost: Double)

/**
 * Moves, turns and stretches a drawn [line] until it lies on the trails as well as possible. It may be off by [reach] at
 * first, and no point counts more than [limit]. Both are in meters on the ground.
 */
internal class LineSlider(line: List<Corner>, private val trails: TrailMap, private val reach: Double, private val limit: Double) {
    private val samples = line.evenly(line.length() / SAMPLES)
    private val middle = samples.reduce(Corner::plus) * (1.0 / samples.size)

    /** Returns the best positions, which are clearly different from each other. */
    fun slide(position: Similarity): List<Similarity> {
        val start = position.toMap(middle)
        val width = reach / start.groundScale
        val shapes = steps(MAX_TURN * PI / 180, STEPS).flatMap { turn ->
            steps(MAX_STRETCH, STEPS).map { position.changed(middle, start, Corner(cos(turn), sin(turn)) * (1 + it)) }
        }
        val fits = shapes.parallelMap { tryShifts(it, start, width) }.flatten().sortedBy { it.cost }
        val best = mutableListOf<Fit>()
        for (fit in fits) {
            if (best.size < MAX_STARTS && best.all { it.middle.distanceTo(fit.middle) > START_DISTANCE * width }) best += fit
        }
        return best.parallelMap { polish(it, width / (SHIFTS / 2)).position }
    }

    private fun tryShifts(shape: Similarity, start: Corner, width: Double): List<Fit> {
        // All shifts share the same rotation and scale. Only the four best need to be kept.
        val places = samples.map(shape::toMap)
        val best = mutableListOf<Fit>()
        val shifts = steps(width, SHIFTS)
        for (y in shifts) next@ for (x in shifts) {
            val worst = if (best.size < STARTS_PER_SHAPE) Double.POSITIVE_INFINITY else best.last().cost
            val bound = worst * places.size
            var sum = 0.0
            for (place in places) {
                sum += trails.distanceAt(place.x + x, place.y + y, limit.toFloat())
                // The remaining distances and the penalty for moving can only increase the cost.
                if (sum > bound) continue@next
            }
            val far = (x * x + y * y) / (width * width)
            val cost = sum / places.size + SHIFT_COST * limit * far
            if (cost >= worst) continue
            val center = start + Corner(x, y)
            val index = best.indexOfLast { it.cost <= cost } + 1
            best.add(index, Fit(shape.changed(middle, center, NO_TURN), center, cost))
            if (best.size > STARTS_PER_SHAPE) best.removeAt(best.lastIndex)
        }
        return best
    }

    /** Takes smaller and smaller steps as long as they bring the line closer to the trails. */
    private fun polish(rough: Fit, firstStep: Double): Fit {
        var best = Fit(rough.position, rough.middle, cost(rough.position))
        var step = firstStep
        var turn = MAX_TURN * PI / 180 / 4
        while (step * rough.middle.groundScale > SMALLEST_STEP) {
            val better = best.neighbours(step, turn).minBy { it.cost }
            if (better.cost < best.cost) {
                best = better
            } else {
                step /= 2
                turn /= 2
            }
        }
        return best
    }

    private fun Fit.neighbours(step: Double, turn: Double): List<Fit> {
        val moved = listOf(Corner(step, 0.0), Corner(-step, 0.0), Corner(0.0, step), Corner(0.0, -step)).map { this.middle + it to NO_TURN }
        val turned = listOf(Corner(cos(turn), sin(turn)), Corner(cos(turn), -sin(turn)), Corner(1 + turn, 0.0), Corner(1 - turn, 0.0))
            .map { this.middle to it }
        return (moved + turned).map { (place, change) ->
            val changed = position.changed(this@LineSlider.middle, place, change)
            Fit(changed, place, cost(changed))
        }
    }

    private fun cost(position: Similarity) = samples.sumOf { sample ->
        val place = position.toMap(sample)
        trails.distanceAt(place.x, place.y, limit.toFloat()).toDouble()
    } / samples.size
}

private val NO_TURN = Corner(1.0, 0.0)

private fun steps(width: Double, count: Int): List<Double> = List(count) { width * (2.0 * it / (count - 1) - 1) }
