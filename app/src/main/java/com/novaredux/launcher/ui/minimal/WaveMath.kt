package com.novaredux.launcher.ui.minimal

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp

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

    // How far a letter `distance` from the finger moves away from it, as a
    // fisheye does: most room right by the finger, given back towards the
    // wave's reach, where the letters are small. They keep their order.
    fun spread(distance: Float, radius: Float): Float {
        val part = if (radius <= 0f) 1f else abs(distance) / radius
        if (part >= 1f) return 0f
        val left = 1f - part * part
        return distance * SPREAD * left * left
    }

    // The next frame of a value on its way: after `tau` milliseconds about
    // two thirds of the way there, whatever the frame rate, and there for
    // good once the rest wouldn't show. At once with no `tau`.
    fun ease(from: Float, to: Float, millis: Long, tau: Float): Float {
        if (tau <= 0f) return to
        val next = to - (to - from) * exp(-millis / tau)
        return if (abs(to - next) < NEAR) to else next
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

    private const val SPREAD = 0.7f
    private const val NEAR = 0.004f
}
