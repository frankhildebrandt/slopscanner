package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box

/**
 * Finds the rectangle whose cells have the highest sum of their [score]. For every pair of a left and a right side, the best
 * rows are found in a single pass: a run of rows starts anew as soon as its sum is of no use to the rows that follow.
 */
fun findBestRectangle(columns: Int, rows: Int, score: (column: Int, row: Int) -> Int): Box {
    var best = Box(0, 0, 0, 0)
    var bestSum = 0
    for (left in 0 until columns) {
        val sums = IntArray(rows)
        for (right in left until columns) {
            var top = 0
            var sum = 0
            for (row in 0 until rows) {
                sums[row] += score(right, row)
                if (sum <= 0) {
                    sum = 0
                    top = row
                }
                sum += sums[row]
                if (sum > bestSum) {
                    bestSum = sum
                    best = Box(left, top, right + 1, row + 1)
                }
            }
        }
    }
    return best
}
