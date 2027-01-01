package com.novaredux.launcher.modes.minimal

// Minimal mode's widgets (#40), in their stack's order, as stored: "id:provider"
// entries joined by commas, the provider (a flattened component name) kept
// so an imported list can be checked against what this phone has bound.
object MinimalWidgets {

    // As many as Niagara's stack takes.
    const val MOST = 4

    data class Entry(val id: Int, val provider: String)

    fun parse(raw: String): List<Entry> = raw.split(',').mapNotNull { part ->
        val id = part.substringBefore(':').trim().toIntOrNull() ?: return@mapNotNull null
        Entry(id, part.substringAfter(':', "")).takeIf { id > 0 }
    }

    fun encode(entries: List<Entry>): String = entries.joinToString(",") { "${it.id}:${it.provider}" }

    // One more at the end; past the most, the oldest goes (handed back to
    // free its id).
    fun added(raw: String, entry: Entry): Pair<String, List<Entry>> {
        val all = parse(raw).filterNot { it.id == entry.id } + entry
        val dropped = all.dropLast(MOST)
        return encode(all.takeLast(MOST)) to dropped
    }

    fun removed(raw: String, id: Int): String = encode(parse(raw).filterNot { it.id == id })

    // A widget moved one place along the stack (+1) or back (-1).
    fun moved(raw: String, id: Int, by: Int): String {
        val all = parse(raw)
        val from = all.indexOfFirst { it.id == id }
        val to = from + by
        if (from < 0 || to !in all.indices) return raw
        return encode(all.toMutableList().apply { add(to, removeAt(from)) })
    }

    // A widget under a new id, in the same place.
    fun rebound(raw: String, id: Int, to: Int): String =
        encode(parse(raw).map { if (it.id == id) it.copy(id = to) else it })

    // Those still bound to their provider here (an import from another
    // phone brings ids this one never gave out).
    fun kept(raw: String, bound: (Int, String) -> Boolean): String =
        encode(parse(raw).filter { bound(it.id, it.provider) })
}
