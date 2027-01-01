package org.tenda.launcher.core

/** Stable, platform-independent workspace state. Pin order is explicit and duplicates are forbidden. */
data class Workspace(
    val pins: List<String> = emptyList(),
    val columns: Int = 4,
    val lite: Boolean = false,
    val light: Boolean = false,
    val labels: Boolean = true,
    val profileId: Int = PERSONAL_PROFILE_ID,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
) {
    fun pin(id: String) =
        if (id.isBlank() || id.length > MAX_COMPONENT_LEN || id in pins || pins.size >= MAX_PINS) this
        else copy(pins = pins + id)

    fun unpin(id: String) = copy(pins = pins.filterNot { it == id })

    fun move(id: String, offset: Int): Workspace {
        val from = pins.indexOf(id)
        if (from < 0) return this
        val to = (from + offset.toLong()).coerceIn(0L, pins.lastIndex.toLong()).toInt()
        val next = pins.toMutableList()
        next.add(to, next.removeAt(from))
        return copy(pins = next)
    }

    fun sanitized(): Workspace = copy(
        pins = pins.filter { it.isNotBlank() && it.length <= MAX_COMPONENT_LEN }.distinct().take(MAX_PINS),
        columns = columns.coerceIn(MIN_COLUMNS, MAX_COLUMNS),
        profileId = if (profileId >= 0) profileId else PERSONAL_PROFILE_ID,
        schemaVersion = CURRENT_SCHEMA_VERSION,
    )

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        const val PERSONAL_PROFILE_ID = 0
        const val MIN_COLUMNS = 3
        const val MAX_COLUMNS = 6
        const val MAX_PINS = 96
        const val MAX_COMPONENT_LEN = 512
    }
}
