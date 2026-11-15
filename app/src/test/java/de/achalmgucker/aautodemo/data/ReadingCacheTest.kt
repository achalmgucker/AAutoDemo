package de.achalmgucker.aautodemo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingCacheTest {

    private fun reading(key: String, value: Float? = null) = SensorReading(
        key = key, name = key, source = SensorSource.PHONE, type = "t",
        values = listOfNotNull(value), available = true,
    )

    @Test
    fun `reihenfolge bleibt bei updates erhalten`() {
        val cache = ReadingCache()
        cache.replaceAll(listOf(reading("a"), reading("b"), reading("c")))
        cache.putAll(listOf(reading("b", 2f)))
        cache.update("a") { it.copy(values = listOf(1f)) }

        val snapshot = cache.snapshot()
        assertEquals(listOf("a", "b", "c"), snapshot.map { it.key })
        assertEquals(listOf(1f), snapshot[0].values)
        assertEquals(listOf(2f), snapshot[1].values)
    }

    @Test
    fun `update ignoriert unbekannte schluessel`() {
        val cache = ReadingCache()
        cache.update("x") { it.copy(values = listOf(1f)) }
        assertTrue(cache.snapshot().isEmpty())
    }

    @Test
    fun `snapshot ist eine kopie`() {
        val cache = ReadingCache()
        cache.replaceAll(listOf(reading("a")))
        val before = cache.snapshot()
        cache.clear()
        assertEquals(1, before.size)
        assertTrue(cache.snapshot().isEmpty())
    }
}
