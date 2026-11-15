package de.achalmgucker.aautodemo.car

import org.junit.Assert.assertEquals
import org.junit.Test

class PagingTest {

    @Test
    fun `alles passt auf eine seite`() {
        assertEquals(1, Paging.pageCount(6, 6))
        assertEquals(listOf(1, 2, 3), Paging.page(listOf(1, 2, 3), 0, 6))
    }

    @Test
    fun `mehrere seiten reservieren eine zeile fuer weitere werte`() {
        val items = (1..7).toList()
        assertEquals(2, Paging.pageCount(items.size, 6))
        assertEquals(listOf(1, 2, 3, 4, 5), Paging.page(items, 0, 6))
        assertEquals(listOf(6, 7), Paging.page(items, 1, 6))
    }

    @Test
    fun `leere liste und ungueltige seiten`() {
        assertEquals(1, Paging.pageCount(0, 6))
        assertEquals(emptyList<Int>(), Paging.page(emptyList<Int>(), 0, 6))
        assertEquals(emptyList<Int>(), Paging.page(listOf(1, 2), 5, 6))
    }

    @Test
    fun `sehr kleines limit`() {
        val items = (1..3).toList()
        // Limit < 2 wird auf 2 angehoben: 1 Wert + „Weitere Werte“ je Seite.
        assertEquals(3, Paging.pageCount(items.size, 1))
        assertEquals(listOf(2), Paging.page(items, 1, 1))
    }
}
