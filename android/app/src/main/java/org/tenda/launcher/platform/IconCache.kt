package org.tenda.launcher.platform

import android.graphics.drawable.Drawable
import android.util.LruCache

/**
 * Bounded in-memory icon cache keyed by profile + component identifier so profiles never collide.
 * Invalidated on package changes and cleared under memory pressure.
 */
class IconCache(maxEntries: Int = DEFAULT_MAX_ENTRIES) {
    private val cache = LruCache<String, Drawable>(maxEntries.coerceAtLeast(16))

    fun get(entry: AppEntry): Drawable? {
        val key = cacheKey(entry.profileId, entry.id)
        cache.get(key)?.let { return it }
        val loaded = try {
            entry.icon()
        } catch (_: RuntimeException) {
            null
        } ?: return null
        cache.put(key, loaded)
        return loaded
    }

    fun invalidatePackage(packageName: String) {
        val needle = ":$packageName/"
        val snapshot = cache.snapshot().keys
        for (key in snapshot) {
            if (key.contains(needle)) cache.remove(key)
        }
    }

    fun clear() = cache.evictAll()

    companion object {
        const val DEFAULT_MAX_ENTRIES = 128
        fun cacheKey(profileId: Int, componentId: String): String = "$profileId:$componentId"
    }
}
