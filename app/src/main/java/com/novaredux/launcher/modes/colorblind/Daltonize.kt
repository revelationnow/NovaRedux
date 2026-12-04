package com.novaredux.launcher.modes.colorblind

// The correction a color blind eye needs (#39), made the way Android's own
// color correction makes it (daltonization): what the eye can't see of a
// color, the color less its simulation through that eye, is shifted into the
// channels the eye can see and added back. The simulation is in the LMS cone
// space of Viénot, Brettel and Mollon (1999); the shift is Fidaner, Lin and
// Ozguven's. Applied to gamma-encoded RGB, as a ColorMatrix sees it.
class Daltonize private constructor() {

    enum class Kind { PROTAN, DEUTAN, TRITAN }

    companion object {

        // A 4x5 ColorMatrix, row by row: red, green, blue, then alpha kept.
        fun matrix(kind: Kind): FloatArray {
            val seen = multiply(LMS_TO_RGB, multiply(simulation(kind), RGB_TO_LMS))
            val shift = if (kind == Kind.TRITAN) SHIFT_TRITAN else SHIFT_RED_GREEN
            val correction = add(IDENTITY, multiply(shift, subtract(IDENTITY, seen)))
            return FloatArray(MATRIX_SIZE).also { out ->
                for (row in 0..2) for (col in 0..2) out[row * ROW_SIZE + col] = correction[row][col].toFloat()
                out[ALPHA] = 1f
            }
        }

        private fun simulation(kind: Kind): Array<DoubleArray> = when (kind) {
            Kind.PROTAN -> SIM_PROTAN
            Kind.DEUTAN -> SIM_DEUTAN
            Kind.TRITAN -> SIM_TRITAN
        }

        private fun multiply(a: Array<DoubleArray>, b: Array<DoubleArray>) =
            Array(SIDE) { row -> DoubleArray(SIDE) { col -> (0 until SIDE).sumOf { a[row][it] * b[it][col] } } }

        private fun add(a: Array<DoubleArray>, b: Array<DoubleArray>) =
            Array(SIDE) { row -> DoubleArray(SIDE) { col -> a[row][col] + b[row][col] } }

        private fun subtract(a: Array<DoubleArray>, b: Array<DoubleArray>) =
            Array(SIDE) { row -> DoubleArray(SIDE) { col -> a[row][col] - b[row][col] } }

        private const val SIDE = 3
        private const val ROW_SIZE = 5
        private const val MATRIX_SIZE = 20
        private const val ALPHA = 18

        private val IDENTITY = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0)
        )

        private val RGB_TO_LMS = arrayOf(
            doubleArrayOf(17.8824, 43.5161, 4.11935),
            doubleArrayOf(3.45565, 27.1554, 3.86714),
            doubleArrayOf(0.0299566, 0.184309, 1.46709)
        )
        private val LMS_TO_RGB = arrayOf(
            doubleArrayOf(0.0809444479, -0.130504409, 0.116721066),
            doubleArrayOf(-0.0102485335, 0.0540193266, -0.113614708),
            doubleArrayOf(-0.000365296938, -0.00412161469, 0.693511405)
        )

        // What each eye makes of a color, in LMS.
        private val SIM_PROTAN = arrayOf(
            doubleArrayOf(0.0, 2.02344, -2.52581),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0)
        )
        private val SIM_DEUTAN = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.494207, 0.0, 1.24827),
            doubleArrayOf(0.0, 0.0, 1.0)
        )
        private val SIM_TRITAN = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(-0.395913, 0.801109, 0.0)
        )

        // Where what isn't seen goes: red-green's into green and blue,
        // blue-yellow's into red and green.
        private val SHIFT_RED_GREEN = arrayOf(
            doubleArrayOf(0.0, 0.0, 0.0),
            doubleArrayOf(0.7, 1.0, 0.0),
            doubleArrayOf(0.7, 0.0, 1.0)
        )
        private val SHIFT_TRITAN = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.7),
            doubleArrayOf(0.0, 1.0, 0.7),
            doubleArrayOf(0.0, 0.0, 0.0)
        )
    }
}
