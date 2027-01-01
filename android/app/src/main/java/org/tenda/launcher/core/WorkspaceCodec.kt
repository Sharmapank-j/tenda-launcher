package org.tenda.launcher.core

/** Source used when loading workspace state, supporting transparent recovery diagnostics. */
enum class LoadSource {
    PRIMARY,
    LAST_KNOWN_GOOD,
    MIGRATED_V1,
    DEFAULT_FRESH,
    DEFAULT_CORRUPT,
    FUTURE_SCHEMA_READ_ONLY,
}

data class LegacyV1Snapshot(
    val pins: List<String>,
    val columns: Int,
    val lite: Boolean,
    val light: Boolean,
    val labels: Boolean,
)

data class WorkspaceLoadResult(
    val state: Workspace,
    val source: LoadSource,
    val readOnlyFutureSchema: Boolean = false,
    val droppedForeignPins: Int = 0,
    val droppedInvalidPins: Int = 0,
) {
    val recovered: Boolean
        get() = source == LoadSource.LAST_KNOWN_GOOD || source == LoadSource.DEFAULT_CORRUPT
}

/**
 * Pure-Kotlin, dependency-free strict JSON codec for versioned workspace persistence (schema v2).
 * Enforces byte size caps, nesting depth limits, profile isolation, and safe migration from v1.
 */
object WorkspaceCodec {
    const val MAX_PAYLOAD_BYTES = 64 * 1024
    private const val MAX_DEPTH = 4

    fun isValidComponentId(id: String): Boolean {
        if (id.isEmpty() || id.length > Workspace.MAX_COMPONENT_LEN) return false
        if (id.any { it.code < 0x20 || it.code == 0x7F }) return false
        val slash = id.indexOf('/')
        return slash > 0 && slash < id.lastIndex && id.indexOf('/', slash + 1) < 0 &&
            id.substring(0, slash).isNotBlank() && id.substring(slash + 1).isNotBlank()
    }

    fun encode(workspace: Workspace): String {
        val clean = workspace.sanitized()
        val sb = StringBuilder(256)
        sb.append("{\"schemaVersion\":").append(Workspace.CURRENT_SCHEMA_VERSION)
        sb.append(",\"profileId\":").append(clean.profileId)
        sb.append(",\"columns\":").append(clean.columns)
        sb.append(",\"lite\":").append(clean.lite)
        sb.append(",\"light\":").append(clean.light)
        sb.append(",\"labels\":").append(clean.labels)
        sb.append(",\"pins\":[")
        clean.pins.forEachIndexed { i, component ->
            if (i > 0) sb.append(',')
            sb.append("{\"component\":")
            appendJsonString(sb, component)
            sb.append(",\"profile\":").append(clean.profileId).append('}')
        }
        sb.append("]}")
        return sb.toString()
    }

    /** Returns null if malformed, oversized, or wrong type; returns FUTURE_SCHEMA_READ_ONLY when newer. */
    fun decode(raw: String, expectedProfileId: Int = Workspace.PERSONAL_PROFILE_ID): WorkspaceLoadResult? {
        if (raw.isBlank() || raw.toByteArray(Charsets.UTF_8).size > MAX_PAYLOAD_BYTES) return null
        val root = try {
            MiniJsonParser(raw).parse() as? Map<*, *> ?: return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        val version = (root["schemaVersion"] as? Long)?.toInt() ?: return null
        if (version < 1) return null
        if (version > Workspace.CURRENT_SCHEMA_VERSION) {
            return WorkspaceLoadResult(
                state = Workspace(profileId = expectedProfileId),
                source = LoadSource.FUTURE_SCHEMA_READ_ONLY,
                readOnlyFutureSchema = true,
            )
        }
        val docProfile = (root["profileId"] as? Long)?.toInt() ?: Workspace.PERSONAL_PROFILE_ID
        val columns = ((root["columns"] as? Long)?.toInt() ?: 4).coerceIn(Workspace.MIN_COLUMNS, Workspace.MAX_COLUMNS)
        val lite = root["lite"] as? Boolean ?: false
        val light = root["light"] as? Boolean ?: false
        val labels = root["labels"] as? Boolean ?: true
        val rawPins = root["pins"] as? List<*> ?: return null

        var droppedForeign = 0
        var droppedInvalid = 0
        val seen = LinkedHashSet<String>()
        if (docProfile != expectedProfileId) {
            // Never merge a workspace belonging to another profile into the active profile.
            return WorkspaceLoadResult(
                state = Workspace(columns = columns, lite = lite, light = light, labels = labels, profileId = expectedProfileId),
                source = LoadSource.PRIMARY,
                droppedForeignPins = rawPins.size,
            )
        }
        for (item in rawPins) {
            if (seen.size >= Workspace.MAX_PINS) {
                droppedInvalid++
                continue
            }
            when (item) {
                is Map<*, *> -> {
                    val comp = item["component"] as? String
                    val prof = (item["profile"] as? Long)?.toInt()
                    if (comp == null || prof == null || !isValidComponentId(comp)) {
                        droppedInvalid++
                    } else if (prof != expectedProfileId) {
                        droppedForeign++
                    } else {
                        seen.add(comp)
                    }
                }
                is String -> {
                    // Accept legacy flat strings only inside schema v1 payloads.
                    if (version == 1 && isValidComponentId(item)) seen.add(item) else droppedInvalid++
                }
                else -> droppedInvalid++
            }
        }
        return WorkspaceLoadResult(
            state = Workspace(
                pins = seen.toList(),
                columns = columns,
                lite = lite,
                light = light,
                labels = labels,
                profileId = expectedProfileId,
                schemaVersion = Workspace.CURRENT_SCHEMA_VERSION,
            ),
            source = if (version == 1) LoadSource.MIGRATED_V1 else LoadSource.PRIMARY,
            droppedForeignPins = droppedForeign,
            droppedInvalidPins = droppedInvalid,
        )
    }

    fun migrateFromV1(
        legacy: LegacyV1Snapshot,
        expectedProfileId: Int = Workspace.PERSONAL_PROFILE_ID,
    ): WorkspaceLoadResult {
        var droppedInvalid = 0
        val seen = LinkedHashSet<String>()
        for (item in legacy.pins) {
            if (seen.size >= Workspace.MAX_PINS || !isValidComponentId(item)) {
                droppedInvalid++
            } else {
                seen.add(item)
            }
        }
        return WorkspaceLoadResult(
            state = Workspace(
                pins = seen.toList(),
                columns = legacy.columns.coerceIn(Workspace.MIN_COLUMNS, Workspace.MAX_COLUMNS),
                lite = legacy.lite,
                light = legacy.light,
                labels = legacy.labels,
                profileId = expectedProfileId,
                schemaVersion = Workspace.CURRENT_SCHEMA_VERSION,
            ),
            source = LoadSource.MIGRATED_V1,
            droppedInvalidPins = droppedInvalid,
        )
    }

    /** Deterministic recovery order: primary -> last-known-good -> v1 migration -> safe default. */
    fun resolveLoad(
        primaryRaw: String?,
        lkgRaw: String?,
        legacyV1: LegacyV1Snapshot?,
        expectedProfileId: Int = Workspace.PERSONAL_PROFILE_ID,
    ): WorkspaceLoadResult {
        if (primaryRaw != null) {
            decode(primaryRaw, expectedProfileId)?.let { return it }
        }
        if (lkgRaw != null) {
            decode(lkgRaw, expectedProfileId)?.let { decoded ->
                if (decoded.readOnlyFutureSchema) return decoded
                return decoded.copy(source = LoadSource.LAST_KNOWN_GOOD)
            }
        }
        if (legacyV1 != null) {
            return migrateFromV1(legacyV1, expectedProfileId)
        }
        val corrupt = primaryRaw != null || lkgRaw != null
        return WorkspaceLoadResult(
            state = Workspace(profileId = expectedProfileId),
            source = if (corrupt) LoadSource.DEFAULT_CORRUPT else LoadSource.DEFAULT_FRESH,
        )
    }

    private fun appendJsonString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) {
                    sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
    }

    /** Minimal strict JSON parser bounded by depth and payload size. */
    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parse(): Any? {
            skipWs()
            val v = parseValue(0)
            skipWs()
            if (pos != src.length) throw IllegalArgumentException("Trailing characters")
            return v
        }

        private fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) throw IllegalArgumentException("Max depth exceeded")
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected EOF")
            return when (val c = src[pos]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> consume("true", true)
                'f' -> consume("false", false)
                'n' -> consume("null", null)
                '-', in '0'..'9' -> parseLong()
                else -> throw IllegalArgumentException("Unexpected token: $c")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWs()
                if (peek() != '"') throw IllegalArgumentException("Expected string key")
                val key = parseString()
                skipWs()
                expect(':')
                val value = parseValue(depth)
                map[key] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}'")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']'")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\') {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Short unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            val code = hex.toIntOrNull(16) ?: throw IllegalArgumentException("Invalid unicode escape")
                            sb.append(code.toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape: $esc")
                    }
                } else if (c.code < 0x20) {
                    throw IllegalArgumentException("Unescaped control char")
                } else {
                    sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseLong(): Long {
            val start = pos
            if (peek() == '-') pos++
            if (pos >= src.length || src[pos] !in '0'..'9') throw IllegalArgumentException("Invalid number")
            while (pos < src.length && src[pos] in '0'..'9') pos++
            return src.substring(start, pos).toLongOrNull() ?: throw IllegalArgumentException("Number overflow")
        }

        private fun <T> consume(literal: String, value: T): T {
            if (!src.startsWith(literal, pos)) throw IllegalArgumentException("Invalid literal")
            pos += literal.length
            return value
        }

        private fun skipWs() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) pos++
        }

        private fun expect(ch: Char) {
            if (peek() != ch) throw IllegalArgumentException("Expected '$ch'")
            pos++
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
    }
}
