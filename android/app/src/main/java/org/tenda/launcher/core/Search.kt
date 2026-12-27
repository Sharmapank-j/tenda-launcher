package org.tenda.launcher.core

import java.util.Locale

/** Shared ranking contract: exact, prefix, word-prefix, substring, then subsequence. */
object Search {
    fun normalize(value: String) = value.trim().lowercase(Locale.ROOT)
    fun score(label: String, query: String): Int? {
        val s = normalize(label); val q = normalize(query)
        if (q.isEmpty()) return 0
        if (s == q) return 0
        if (s.startsWith(q)) return 10
        if (s.split(Regex("\\s+")).any { it.startsWith(q) }) return 20
        if (s.contains(q)) return 30
        var i = 0
        for (c in s) if (i < q.length && c == q[i]) i++
        return if (i == q.length) 40 else null
    }
    fun rank(labels: List<String>, query: String): List<Int> = labels.indices
        .mapNotNull { i -> score(labels[i], query)?.let { i to it } }
        .sortedWith(compareBy<Pair<Int, Int>> { it.second }.thenBy { it.first }).map { it.first }
}

/** A native failure degrades to equivalent Kotlin search instead of breaking HOME. */
object NativeSearch {
    private val loaded = try { System.loadLibrary("tenda_android"); true } catch (_: LinkageError) { false } catch (_: SecurityException) { false }
    private external fun rankNative(labels: Array<String>, query: String): IntArray?
    fun rank(labels: List<String>, query: String): List<Int> {
        if (loaded) {
            try {
                val result = rankNative(labels.map(Search::normalize).toTypedArray(), Search.normalize(query))
                if (result != null && result.all { it in labels.indices } && result.toSet().size == result.size) return result.toList()
            } catch (_: LinkageError) { /* Kotlin fallback */ }
        }
        return Search.rank(labels, query)
    }
}
