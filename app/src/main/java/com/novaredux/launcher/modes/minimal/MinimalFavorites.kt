package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.data.LaunchableApp

// Minimal mode's favorites (#40), in the order they show, as stored: each
// app's "userSerial/package/class", one to a line. An app not installed now
// keeps its place.
object MinimalFavorites {

    fun key(app: LaunchableApp): String = "${app.userSerial}/${app.packageName}/${app.className}"

    fun parse(raw: String): List<String> = raw.split(MARK).filter { it.isNotEmpty() }.distinct()

    fun encode(keys: List<String>): String = keys.joinToString(MARK.toString())

    // The favorites among these apps, in their own order.
    fun among(raw: String, apps: List<LaunchableApp>): List<LaunchableApp> {
        val keys = parse(raw)
        if (keys.isEmpty()) return emptyList()
        val byKey = apps.associateBy(::key)
        return keys.mapNotNull(byKey::get)
    }

    // The first `most` of the recent apps that aren't favorites.
    fun others(recent: List<LaunchableApp>, favorites: List<LaunchableApp>, most: Int): List<LaunchableApp> {
        val taken = favorites.mapTo(HashSet(), ::key)
        return recent.filterNot { key(it) in taken }.take(most)
    }

    // In at the end, or out.
    fun toggled(raw: String, key: String): String = parse(raw).let { encode(if (key in it) it - key else it + key) }

    // One place up (-1) or down (+1) among those that show: it trades places
    // with that neighbour, past any that don't.
    fun moved(raw: String, key: String, by: Int, showing: List<String>): String {
        val keys = parse(raw).toMutableList()
        val at = showing.indexOf(key)
        val other = if (at < 0) null else showing.getOrNull(at + by)
        val from = keys.indexOf(key)
        val to = keys.indexOf(other)
        if (from < 0 || to < 0) return raw
        keys[from] = keys[to].also { keys[to] = keys[from] }
        return encode(keys)
    }

    // A checklist's answer: those still checked keep their order, new ones
    // go last, and those it didn't list stay.
    fun chosen(raw: String, listed: List<String>, checked: Set<String>): String {
        val before = parse(raw)
        val kept = before.filter { it !in listed || it in checked }
        return encode(kept + listed.filter { it in checked && it !in before })
    }

    private const val MARK = '\n'
}
