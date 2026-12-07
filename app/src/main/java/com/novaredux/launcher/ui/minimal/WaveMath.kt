package com.novaredux.launcher.ui.minimal

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// The wave alphabet's geometry (WaveAlphabetView), apart from the view so it
// can be tested: where each letter rests, how much a finger near it swells
// it, and which letter the finger is on.
internal object WaveMath {

    // Each of `count` letters' resting centre, evenly down [top, bottom], at
    // most `maxPitch` apart: a short alphabet sits in the middle of the room
    // rather than spread thin down it.
    fun centers(count: Int, top: Float, bottom: Float, maxPitch: Float): FloatArray {
        if (count <= 0) return FloatArray(0)
        val room = (bottom - top).coerceAtLeast(0f)
        val pitch = minOf(room / count, maxPitch)
        val first = top + (room - pitch * count) / 2f + pitch / 2f
        return FloatArray(count) { first + it * pitch }
    }

    // How much a letter `distance` from the finger swells: all the way under
    // it, easing off to nothing at `radius` and beyond (a raised cosine, so
    // the wave has no corners as the finger moves).
    fun swell(distance: Float, radius: Float): Float {
        val away = abs(distance)
        return if (radius <= 0f || away >= radius) 0f else (1f + cos(PI * away / radius).toFloat()) / 2f
    }

    // The letter nearest `y`: the first or the last past either end, none
    // with no letters.
    fun nearest(centers: FloatArray, y: Float): Int {
        var best = -1
        for (i in centers.indices) {
            if (best < 0 || abs(centers[i] - y) < abs(centers[best] - y)) best = i
        }
        return best
    }
}
