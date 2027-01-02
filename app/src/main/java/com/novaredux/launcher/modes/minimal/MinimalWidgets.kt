package com.novaredux.launcher.modes.minimal

// Minimal mode's widgets (#40), in their stack's order, as stored: "id:provider"
// entries joined by commas, the provider (a flattened component name) kept
// so an imported list can be checked against what this phone has bound. One
// whose id means nothing here (a backup loaded into a fresh install, or from
// another phone) keeps its place under an id below zero, and waits there to
// be bound anew (WidgetController.rebindMinimal).
object MinimalWidgets {

    // As many as Niagara's stack takes.
    const val MOST = 4

    data class Entry(val id: Int, val provider: String)

    fun parse(raw: String): List<Entry> = raw.split(',').mapNotNull { part ->
        val id = part.substringBefore(':').trim().toIntOrNull() ?: return@mapNotNull null
        Entry(id, part.substringAfter(':', "")).takeIf { id != 0 }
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

    // An imported list as this phone has it: those not bound to their
    // provider here (another phone's ids, or this one's from before a
    // reinstall) wait, each under an id of its own.
    fun restored(raw: String, bound: (Int, String) -> Boolean): String =
        encode(
            parse(raw).mapIndexed { at, entry ->
                if (entry.id > 0 && bound(entry.id, entry.provider)) entry else entry.copy(id = -(at + 1))
            }
        )

    fun waiting(raw: String): Int = parse(raw).count { it.id < 0 }

    // A widget whose id is gone waits from now on, under an id none has.
    fun waits(raw: String, id: Int): String {
        val lowest = parse(raw).minOfOrNull { it.id } ?: 0
        return rebound(raw, id, lowest.coerceAtMost(0) - 1)
    }

    // A widget just bound, in the place of the first of its provider's that
    // waits; null when none does.
    fun filled(raw: String, provider: String, id: Int): String? =
        parse(raw).firstOrNull { it.id < 0 && it.provider == provider }?.let { rebound(raw, it.id, id) }
}
