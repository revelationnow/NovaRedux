package com.novaredux.launcher.modes.tile

// Where Start's tiles go (#41): a grid four small squares wide, each tile
// in reading order at the first place it fits, as Windows Phone packed
// them. A medium tile (2x2) starts on a half of the row, a wide one (4x2)
// takes a whole row, a small one (1x1) fills any square, so small tiles
// gather in the gaps beside medium ones.
object TileGrid {

    const val COLUMNS = 4

    enum class Size(val width: Int, val height: Int, val code: String) {
        SMALL(1, 1, "S"),
        MEDIUM(2, 2, "M"),
        WIDE(COLUMNS, 2, "W")
    }

    data class Place(val column: Int, val row: Int)

    fun pack(sizes: List<Size>): List<Place> {
        val taken = mutableListOf<BooleanArray>()
        fun free(column: Int, row: Int, size: Size): Boolean {
            for (y in row until row + size.height) {
                while (taken.size <= y) taken.add(BooleanArray(COLUMNS))
                for (x in column until column + size.width) if (taken[y][x]) return false
            }
            return true
        }
        return sizes.map { size ->
            val step = if (size == Size.SMALL) 1 else size.width
            var row = 0
            var place: Place? = null
            while (place == null) {
                place = (0..COLUMNS - size.width step step).firstOrNull { free(it, row, size) }?.let { Place(it, row) }
                row++
            }
            for (y in place.row until place.row + size.height) {
                for (x in place.column until place.column + size.width) taken[y][x] = true
            }
            place
        }
    }

    // Each item's size other than medium, as stored: "itemId:S" or
    // "itemId:W", joined by commas.
    fun sizes(raw: String): Map<String, Size> = raw.split(',').mapNotNull { part ->
        val size = Size.entries.firstOrNull { it.code == part.substringAfterLast(':', "") } ?: return@mapNotNull null
        part.substringBeforeLast(':').takeIf { it.isNotEmpty() }?.let { it to size }
    }.toMap()

    fun withSize(raw: String, itemId: String, size: Size): String {
        val all = sizes(raw) + (itemId to size)
        return all.filterValues { it != Size.MEDIUM }.entries.joinToString(",") { "${it.key}:${it.value.code}" }
    }
}
