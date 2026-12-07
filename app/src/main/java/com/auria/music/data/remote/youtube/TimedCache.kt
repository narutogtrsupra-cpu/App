package com.auria.music.data.remote.youtube

/**
 * Small in-memory cache whose entries expire. It stops the same search from being sent to YouTube twice in a
 * few minutes, which matters because every search costs about 101 units of a 10,000-unit daily quota.
 * Thread-safe. Nothing is written to disk.
 */
internal class TimedCache<K : Any, V : Any>(
    private val maxSize: Int,
    private val ttlMs: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class Entry<V>(val value: V, val storedAt: Long)

    // Access order, so the least recently used entry is dropped first.
    private val map = object : LinkedHashMap<K, Entry<V>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, Entry<V>>?): Boolean = size > maxSize
    }

    @Synchronized
    fun get(key: K): V? {
        val entry = map[key] ?: return null
        if (clock() - entry.storedAt >= ttlMs) {
            map.remove(key)
            return null
        }
        return entry.value
    }

    @Synchronized
    fun put(key: K, value: V) {
        map[key] = Entry(value, clock())
    }
}
