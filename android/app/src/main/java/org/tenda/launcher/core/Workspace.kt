package org.tenda.launcher.core

/** Stable, platform-independent workspace state. Pin order is explicit and duplicates are forbidden. */
data class Workspace(val pins: List<String> = emptyList(), val columns: Int = 4, val lite: Boolean = false, val light: Boolean = false, val labels: Boolean = true) {
    fun pin(id: String) = if (id.isBlank() || id in pins || pins.size >= MAX_PINS) this else copy(pins = pins + id)
    fun unpin(id: String) = copy(pins = pins.filterNot { it == id })
    fun move(id: String, offset: Int): Workspace {
        val from = pins.indexOf(id); if (from < 0) return this
        val to = (from + offset.toLong()).coerceIn(0L, pins.lastIndex.toLong()).toInt()
        val next = pins.toMutableList(); next.add(to, next.removeAt(from)); return copy(pins = next)
    }
    companion object { const val MAX_PINS = 96 }
}
