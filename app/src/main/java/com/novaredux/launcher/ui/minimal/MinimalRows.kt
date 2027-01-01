package com.novaredux.launcher.ui.minimal

// Where each row of Minimal mode's list (#40) starts, without laying them
// out: runs of rows, each run's all one height. `apps` is the first of every
// app, after what home opens on.
internal class MinimalRows(private val runs: List<Run>, val apps: Int) {

    data class Run(val count: Int, val height: Int)

    val length: Int = runs.sumOf { it.count * it.height }

    fun start(row: Int): Int {
        var left = row
        var y = 0
        for (run in runs) {
            val passed = left.coerceIn(0, run.count)
            y += passed * run.height
            left -= passed
        }
        return y
    }

    // The row `y` falls on, the first or last for one past either end.
    fun at(y: Int): Int {
        var left = y.coerceAtLeast(0)
        var row = 0
        for (run in runs) {
            val size = run.count * run.height
            if (left < size) return row + left / run.height
            left -= size
            row += run.count
        }
        return (row - 1).coerceAtLeast(0)
    }
}
